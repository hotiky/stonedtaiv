package com.yys.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ModelUtils {
    private static final String MODEL_FOLDER = "upweights/";
    private static final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 获取模型地址列表
     * @param modelList 从数据库获取的模型列表JSON字符串
     * @return 模型地址列表，格式如：["upweights/humandetection1.pt"]
     */
    public static List<String> getModelAddressList(String modelList) {
        try {
            List<Map<String, Object>> models = objectMapper.readValue(modelList, new TypeReference<List<Map<String, Object>>>(){});
            List<String> addresses = new ArrayList<>();
            for (Map<String, Object> model : models) {
                String modelName = (String) model.get("model");
                addresses.add(MODEL_FOLDER + modelName);
            }
            return addresses;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /**
     * 获取模型标签映射
     * @param modelList 从数据库获取的模型列表JSON字符串
     * @return 模型标签映射，格式如：{"humandetection1": ["person"]}
     */
    public static Map<String, List<String>> getModelLabelMap(String modelList) {
        try {
            List<Map<String, Object>> models = objectMapper.readValue(modelList, new TypeReference<List<Map<String, Object>>>(){});
            Map<String, List<String>> labelsMap = new HashMap<>();

            for (Map<String, Object> model : models) {
                String modelName = ((String) model.get("model")).replace(".pt", "");
                List<Map<String, String>> selectedLabels = (List<Map<String, String>>) model.get("modelLabels");
                String allLabelsJson = (String) model.get("modelLabelsJson");

                List<String> labels = new ArrayList<>();

                // 获取所有可能的标签
                List<Map<String, String>> allLabels = objectMapper.readValue(allLabelsJson, new TypeReference<List<Map<String, String>>>(){});

                // 检查哪些标签被选中了
                for (Map<String, String> selectedLabel : selectedLabels) {
                    String selectedLabelValue = selectedLabel.get("label");
                    labels.add(selectedLabelValue);
                }

                labelsMap.put(modelName, labels);
            }

            return labelsMap;
        } catch (Exception e) {
            return new HashMap<>();
        }
    }

    /**
     * 获取模型ID列表
     * @param modelList 从数据库获取的模型列表JSON字符串
     * @return 模型ID列表，格式如：[24]
     */
    public static List<Integer> getModelIdList(String modelList) {
        try {
            List<Map<String, Object>> models = objectMapper.readValue(modelList, new TypeReference<List<Map<String, Object>>>(){});
            List<Integer> idList = new ArrayList<>();
            for (Map<String, Object> model : models) {
                // 处理不同类型的ID（可能是Integer或String）
                Object idObj = model.get("id");
                if (idObj instanceof Integer) {
                    idList.add((Integer) idObj);
                } else if (idObj instanceof String) {
                    idList.add(Integer.parseInt((String) idObj));
                }
            }
            return idList;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
}