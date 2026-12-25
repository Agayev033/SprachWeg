#include <jni.h>
#include <android/log.h>

#include <algorithm>
#include <cstring>
#include <memory>
#include <mutex>
#include <string>
#include <vector>

#include "llama.h"

#define LOG_TAG "SprachWegLlama"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {

struct LlamaSession {
    llama_model* model = nullptr;
    llama_context* ctx = nullptr;
    const llama_vocab* vocab = nullptr;
    std::mutex mutex;
    int32_t n_ctx = 2048;

    ~LlamaSession() {
        if (ctx != nullptr) {
            llama_free(ctx);
            ctx = nullptr;
        }
        if (model != nullptr) {
            llama_model_free(model);
            model = nullptr;
        }
    }
};

std::string jstringToUtf8(JNIEnv* env, jstring value) {
    if (value == nullptr) return {};
    const char* chars = env->GetStringUTFChars(value, nullptr);
    if (chars == nullptr) return {};
    std::string result(chars);
    env->ReleaseStringUTFChars(value, chars);
    return result;
}

std::string formatChatPrompt(const std::string& systemPrompt, const std::string& userPrompt) {
    // ChatML-compatible format supported by Qwen2.5, SmolLM2, and many compact GGUF models.
    std::string prompt;
    if (!systemPrompt.empty()) {
        prompt += "<|im_start|>system\n" + systemPrompt + "<|im_end|>\n";
    }
    prompt += "<|im_start|>user\n" + userPrompt + "<|im_end|>\n<|im_start|>assistant\n";
    return prompt;
}

}  // namespace

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_example_data_ai_NativeLlamaBridge_nativeLoadModel(
    JNIEnv* env,
    jobject /* thiz */,
    jstring jPath,
    jint nThreads,
    jint nCtx
) {
    const std::string modelPath = jstringToUtf8(env, jPath);
    if (modelPath.empty()) {
        LOGE("Model path is empty.");
        return 0L;
    }

    static std::once_flag backendInitFlag;
    std::call_once(backendInitFlag, []() {
        llama_backend_init();
    });

    llama_model_params modelParams = llama_model_default_params();
    modelParams.n_gpu_layers = 0;

    llama_model* model = llama_model_load_from_file(modelPath.c_str(), modelParams);
    if (model == nullptr) {
        LOGE("Failed to load GGUF model from: %s", modelPath.c_str());
        return 0L;
    }

    llama_context_params ctxParams = llama_context_default_params();
    const int32_t safeCtx = std::clamp<int32_t>(nCtx, 512, 4096);
    const int32_t safeThreads = std::clamp<int32_t>(nThreads, 1, 8);
    ctxParams.n_ctx = static_cast<uint32_t>(safeCtx);
    ctxParams.n_batch = 256;
    ctxParams.n_threads = safeThreads;
    ctxParams.n_threads_batch = safeThreads;

    llama_context* ctx = llama_init_from_model(model, ctxParams);
    if (ctx == nullptr) {
        LOGE("Failed to initialize llama_context for model: %s", modelPath.c_str());
        llama_model_free(model);
        return 0L;
    }

    auto session = std::make_unique<LlamaSession>();
    session->model = model;
    session->ctx = ctx;
    session->vocab = llama_model_get_vocab(model);
    session->n_ctx = safeCtx;

    LOGI("Loaded GGUF model (%s) with n_ctx=%d, threads=%d", modelPath.c_str(), safeCtx, safeThreads);
    return reinterpret_cast<jlong>(session.release());
}

JNIEXPORT jstring JNICALL
Java_com_example_data_ai_NativeLlamaBridge_nativeGenerate(
    JNIEnv* env,
    jobject /* thiz */,
    jlong handle,
    jstring jSystemPrompt,
    jstring jUserPrompt,
    jint maxTokens
) {
    if (handle == 0L) {
        return env->NewStringUTF("Error: local GGUF model session is not initialized.");
    }

    auto* session = reinterpret_cast<LlamaSession*>(handle);
    std::lock_guard<std::mutex> lock(session->mutex);

    const std::string systemPrompt = jstringToUtf8(env, jSystemPrompt);
    const std::string userPrompt = jstringToUtf8(env, jUserPrompt);
    const std::string prompt = formatChatPrompt(systemPrompt, userPrompt);

    // Clear KV cache so each turn evaluates cleanly against the provided prompt.
    llama_memory_clear(llama_get_memory(session->ctx), true);

    const int32_t needed = -llama_tokenize(
        session->vocab,
        prompt.c_str(),
        static_cast<int32_t>(prompt.size()),
        nullptr,
        0,
        true,
        true
    );
    if (needed <= 0) {
        return env->NewStringUTF("Error: failed to tokenize prompt.");
    }

    std::vector<llama_token> promptTokens(static_cast<size_t>(needed));
    const int32_t actual = llama_tokenize(
        session->vocab,
        prompt.c_str(),
        static_cast<int32_t>(prompt.size()),
        promptTokens.data(),
        static_cast<int32_t>(promptTokens.size()),
        true,
        true
    );
    if (actual < 0) {
        return env->NewStringUTF("Error: tokenization returned an unexpected length.");
    }
    promptTokens.resize(static_cast<size_t>(actual));

    const int32_t budget = std::clamp<int32_t>(maxTokens, 32, 512);
    if (static_cast<int32_t>(promptTokens.size()) + 16 >= session->n_ctx) {
        return env->NewStringUTF("Error: prompt exceeds local model context window.");
    }

    llama_batch batch = llama_batch_get_one(promptTokens.data(), static_cast<int32_t>(promptTokens.size()));
    if (llama_decode(session->ctx, batch) != 0) {
        LOGE("llama_decode failed on prompt.");
        return env->NewStringUTF("Error: failed to evaluate prompt in llama.cpp.");
    }

    llama_sampler* sampler = llama_sampler_chain_init(llama_sampler_chain_default_params());
    llama_sampler_chain_add(sampler, llama_sampler_init_top_p(0.90f, 1));
    llama_sampler_chain_add(sampler, llama_sampler_init_temp(0.60f));
    llama_sampler_chain_add(sampler, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));

    std::string output;
    output.reserve(static_cast<size_t>(budget) * 4);
    const std::string stopMarker = "<|im_end|>";
    std::vector<char> pieceBuf(256);

    for (int32_t step = 0; step < budget; ++step) {
        const llama_token nextToken = llama_sampler_sample(sampler, session->ctx, -1);
        if (llama_vocab_is_eog(session->vocab, nextToken)) {
            break;
        }

        const int32_t pieceLen = llama_token_to_piece(
            session->vocab,
            nextToken,
            pieceBuf.data(),
            static_cast<int32_t>(pieceBuf.size()),
            0,
            true
        );
        if (pieceLen > 0) {
            output.append(pieceBuf.data(), static_cast<size_t>(pieceLen));
            const size_t stopPos = output.find(stopMarker);
            if (stopPos != std::string::npos) {
                output.erase(stopPos);
                break;
            }
        }

        llama_token single = nextToken;
        llama_batch nextBatch = llama_batch_get_one(&single, 1);
        if (llama_decode(session->ctx, nextBatch) != 0) {
            break;
        }
    }

    llama_sampler_free(sampler);

    // Trim leading/trailing whitespace.
    const size_t first = output.find_first_not_of(" \t\r\n");
    if (first == std::string::npos) {
        return env->NewStringUTF("");
    }
    const size_t last = output.find_last_not_of(" \t\r\n");
    return env->NewStringUTF(output.substr(first, last - first + 1).c_str());
}

JNIEXPORT void JNICALL
Java_com_example_data_ai_NativeLlamaBridge_nativeFreeModel(
    JNIEnv* /* env */,
    jobject /* thiz */,
    jlong handle
) {
    if (handle == 0L) return;
    auto* session = reinterpret_cast<LlamaSession*>(handle);
    delete session;
    LOGI("Released local GGUF model session.");
}

}  // extern "C"
