package cn.glfs.a_call;

import cn.glfs.b_tools.config.CallConfig;
import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.models.ChatCompletion;
import com.openai.models.ChatCompletionCreateParams;

import java.lang.System;


public class CallQwen implements CallLLM{

    public static void main(String[] args) {
        CallQwen callQwen = new CallQwen();
        callQwen.call("你好");
    }

    @Override
    public void call(String prompt) {
        OpenAIClient client = OpenAIOkHttpClient.builder()
                .apiKey(CallConfig.API_KEY)
                .baseUrl(CallConfig.BASE_URL)
                .build();

        ChatCompletionCreateParams chatParam = ChatCompletionCreateParams.builder()
                .addUserMessage(prompt)
                .model(CallConfig.MODEL_NAME)
                .build();

        ChatCompletion chatCompletion = client.chat().completions().create(chatParam);
        String response = chatCompletion.choices().get(0).message().content().get();
        System.out.println(response);
    }
}