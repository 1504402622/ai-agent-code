package cn.glfs.b_tools.utils;

import cn.glfs.b_tools.annos.DefineTool;
import cn.glfs.b_tools.annos.ToolParam;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;

import com.openai.core.JsonArray;
import com.openai.core.JsonValue;
import com.openai.models.ChatCompletionTool;
import com.openai.models.FunctionDefinition;
import com.openai.models.FunctionParameters;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class QwenAgentToolUtils {

    /**
     * 获取agent工具的json描述列表
     */
    public static List<ChatCompletionTool> getToolDescription(Class<?> clazz) {
        List<ChatCompletionTool> tools = new ArrayList<>();

        for (Method method : clazz.getDeclaredMethods()) {
            if (!method.isAnnotationPresent(DefineTool.class)) {
                continue;
            }
            DefineTool toolAnnotation = method.getAnnotation(DefineTool.class);
            String toolName = method.getName();
            String toolDescription = toolAnnotation.description();

            FunctionParameters parameters = buildFunctionParameters(method);
            FunctionDefinition functionDefinition = FunctionDefinition.builder()
                    .name(toolName)
                    .description(toolDescription)
                    .parameters(parameters)
                    .build();
            ChatCompletionTool tool = ChatCompletionTool.builder()
                    .function(functionDefinition)
                    .build();

            tools.add(tool);
        }
        return tools;
    }

    /**
     * 构建FunctionParameters
     */
    private static FunctionParameters buildFunctionParameters(Method method) {
        JSONObject schema = new JSONObject();
        schema.put("type", "object");

        JSONObject properties = new JSONObject();
        List<String> required = new ArrayList<>();
        for (Parameter param : method.getParameters()) {
            if (param.isAnnotationPresent(ToolParam.class)) {
                ToolParam paramAnnotation = param.getAnnotation(ToolParam.class);

                String paramName = param.getName();
                String paramDescription = paramAnnotation.description();
                String paramType = paramAnnotation.type();

                JSONObject paramProps = new JSONObject();
                paramProps.put("type", paramType);
                paramProps.put("description", paramDescription);

                properties.put(paramName, paramProps);
                required.add(paramName);
            }
        }

        if (!properties.isEmpty()) {
            schema.put("properties", properties);
        }

        if (!required.isEmpty()) {
            schema.put("required", required);
        }

        Map<String, JsonValue> additionalProps = new HashMap<>();
        for (String key : schema.keySet()) {
            additionalProps.put(key, JsonArray.from(schema.get(key)));
        }

        return FunctionParameters.builder()
                .additionalProperties(additionalProps)
                .build();
    }
}