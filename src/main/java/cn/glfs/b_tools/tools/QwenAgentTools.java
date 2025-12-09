package cn.glfs.b_tools.tools;

import cn.glfs.b_tools.annos.DefineTool;
import cn.glfs.b_tools.annos.ToolParam;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.FileWriter;
import java.io.IOException;

public class QwenAgentTools {

    private final ObjectMapper objectMapper = new ObjectMapper();


    /**
     * 将指定内容写入本地文件。
     * @param jsonInput 一个包含 'file_path' 和 'content' 的 JSON 字符串。
     * @return 执行结果的描述字符串。
     */
    @DefineTool(description = "将指定内容写入本地文件。")
    public String writeFile(@ToolParam(type = "string", description = "包含 'file_path' 和 'content' 的 JSON 字符串。") String jsonInput) {
        try {
            JsonNode rootNode = objectMapper.readTree(jsonInput);
            String filePath = rootNode.get("file_path").asText();
            String content = rootNode.get("content").asText();
            try (FileWriter writer = new FileWriter(filePath)) {
                writer.write(content);
                return "写入成功";
            } catch (IOException e) {
                return String.format("写入文件 %s 时出错: %s", filePath, e.getMessage());
            }
        } catch (Exception e) {
            return String.format("解析 Action Input 或执行 writeFile 工具时出错: %s", e.getMessage());
        }
    }

}
