package cn.glfs.b_tools.call;

import cn.glfs.b_tools.config.CallConfig;
import cn.glfs.b_tools.tools.QwenAgentTools;

import cn.glfs.b_tools.utils.QwenAgentToolUtils;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.JSONPObject;
import com.fasterxml.jackson.databind.JsonNode;
import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.core.JsonObject;
import com.openai.models.ChatCompletion;
import com.openai.models.ChatCompletionCreateParams;
import com.openai.models.ChatCompletionMessageToolCall;
import com.openai.models.ChatCompletionTool;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;


public class CallQwen implements CallLLM {

    private static final String REACT_PROMPT_TEMPLATE = """
            ## 角色定义
            你是一个强大的 AI 助手，通过思考和使用工具来解决用户的问题。
            
            ## 任务
            你的任务是尽你所能回答以下问题。你可以使用以下工具：
            {tools}
            
            ## 规则
            - Action中只需要返回工具的名字，比如writeFile，不要返回以下格式toolName=writeFile
            - 每次只做一次Reason/Action/ActionInput或者FinalAnswer的输出过程，不要一次性都做了
            - 每次返回的过程中不要自己生成Observation的内容
            - 返回Reason/Action/ActionInput的时候不要生成并返回Observation的内容
            
            ## 输出过程参考
            第一轮
            Reason: 你思考的过程
            Action: 你的下一步动作，你想要执行的工具是哪个，必须是{tools}中的一个
            ActionInput: 你要调用的工具的输入参数是什么
            
            第二轮
            Reason: 你思考的过程
            Action: 你的下一步动作，你想要执行的工具是哪个，必须是{tools}中的一个
            ActionInput: 你要调用的工具的输入参数是什么
            
            第三轮
            Reason: 你思考的过程
            Action: 你的下一步动作，你想要执行的工具是哪个，必须是{tools}中的一个
            ActionInput: 你要调用的工具的输入参数是什么
            
            ...
            
            最后一轮
            FinalAnswer: 表示最终的答案，只需要最后输出就可以了
            
            
            ## 用户需求
            Question: {input}
            
            ## 历史聊天记录
            {history}
            """;

    public static void main(String[] args) {
        CallQwen callQwen = new CallQwen();
        callQwen.toolCall("可以帮我将1-8个数字输入到numbers.txt文件中吗？");
    }

    @Override
    public void toolCall(String prompt) {

        HashMap<String, Method> tools = new HashMap<>();
        try {
            tools.put("writeFile", QwenAgentTools.class.getMethod("writeFile", String.class));
        } catch (NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
        OpenAIClient client = OpenAIOkHttpClient.builder()
                .apiKey(CallConfig.API_KEY)
                .baseUrl(CallConfig.BASE_URL)
                .build();

        List<ChatCompletionTool> toolDescription = QwenAgentToolUtils.getToolDescription(QwenAgentTools.class);

        ChatCompletionCreateParams chatParam = ChatCompletionCreateParams.builder()
                .addUserMessage(prompt)
                .model(CallConfig.MODEL_NAME)
                .tools(toolDescription)
                .build();

        ChatCompletion chatCompletion = client.chat().completions().create(chatParam);
        Optional<List<ChatCompletionMessageToolCall>> chatCompletionMessageToolCalls = chatCompletion.choices().get(0).message().toolCalls();
        chatCompletionMessageToolCalls.ifPresent(toolCalls -> {
            for (ChatCompletionMessageToolCall toolCall : toolCalls) {
                try {
                     executeTool(toolCall, tools);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });

    }





    private String buildPrompt(String input, String history) {
        String prompt = REACT_PROMPT_TEMPLATE.replace("{tools}", QwenAgentToolUtils.getToolDescription(QwenAgentTools.class).toString());
        prompt = prompt.replace("{input}", input);
        prompt = prompt.replace("{history}", history);

        return prompt;
    }


    private static String executeTool(ChatCompletionMessageToolCall toolCall, HashMap<String, Method> tools) throws InvocationTargetException, IllegalAccessException {
        String toolName = toolCall.function().name();
        String toolParams = toolCall.function().arguments();
        Method toolMethod = tools.get(toolName);

        Object[] methodArgs = parseArguments(toolParams, toolMethod);
        Object observation = toolMethod.invoke(new QwenAgentTools(), methodArgs);
        return observation.toString();
    }



    /**
     * 解析参数，根据方法参数类型处理
     */
    private static Object[] parseArguments(String argumentsJson, Method method) {
        try {
            JSONObject argsJson = JSON.parseObject(argumentsJson);

            Class<?>[] paramTypes = method.getParameterTypes();
            Object[] args = new Object[paramTypes.length];

            for (int i = 0; i < paramTypes.length; i++) {
                String paramName = "arg" + i;
                if (!argsJson.containsKey(paramName)) {
                    continue;
                }
                Object paramValue = argsJson.get(paramName);
                if (paramTypes[i] == String.class) {
                    args[i] = paramValue.toString();
                } else {
                    args[i] = paramValue;
                }
            }

            return args;

        } catch (Exception e) {
            System.err.println("解析参数失败: " + e.getMessage());
            return new Object[]{argumentsJson};
        }
    }




}