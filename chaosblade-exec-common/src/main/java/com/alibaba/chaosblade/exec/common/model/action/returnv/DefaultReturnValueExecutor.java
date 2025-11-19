/*
 * Copyright 1999-2019 Alibaba Group Holding Ltd.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.alibaba.chaosblade.exec.common.model.action.returnv;

import com.alibaba.chaosblade.exec.common.util.StringUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.lang.reflect.Method;

/**
 * @author Changjun Xiao
 */
public class DefaultReturnValueExecutor extends BaseReturnValueExecutor {

    public static final String NULL = "null";

    public DefaultReturnValueExecutor(ValueFlagSpec valueFlagSpec) {
        super(valueFlagSpec);
    }

    @Override
    public Object generateReturnValue(ClassLoader classLoader, Method method, String value) {
        if (StringUtil.isBlank(value) || value.equalsIgnoreCase(NULL)) {
            return null;
        }
        Class<?> clazz = method.getReturnType();
        if (String.class == clazz) {
            return value;
        }
        if (byte.class == clazz || Byte.class == clazz) {
            return Byte.valueOf(value);
        }
        if (char.class == clazz || Character.class == clazz) {
            return value.charAt(0);
        }
        if (short.class == clazz || Short.class == clazz) {
            return Short.valueOf(value);
        }
        if (int.class == clazz || Integer.class == clazz) {
            return Integer.valueOf(value);
        }
        if (long.class == clazz || Long.class == clazz) {
            return Long.valueOf(value);
        }
        if (float.class == clazz || Float.class == clazz) {
            return Float.valueOf(value);
        }
        if (double.class == clazz || Double.class == clazz) {
            return Double.valueOf(value);
        }
        if (boolean.class == clazz || Boolean.class == clazz) {
            return Boolean.valueOf(value);
        }
        try {
            /*
             * When using ObjectMapper() to deserialize an object,
             * if fields annotated with JsonProperty or JsonAlias cannot be correctly recognized,
             * the reason is that JsonProperty.class or JsonAlias.class are loaded by different class loaders.
             * As a result, they cannot be properly matched in the jar module, leading to deserialization failure.
             * Therefore, the field names in the JSON string should be adjusted to match the field names of the class
             */
            if (clazz.getName().endsWith(".ws.rs.core.Response")) {

                ObjectMapper objectMapper = new ObjectMapper();
                JsonNode jsonNode = objectMapper.readTree(value);
                String entityType = jsonNode.findValue("entityType").asText();
                JsonNode entity = jsonNode.findValue("entity");
                JsonNode status = jsonNode.get("status");

                Class<?> entityClazz = Class.forName(entityType);
                Method statusMethod = clazz.getMethod("status", int.class);
                Object responseBuilder = statusMethod.invoke(null, status.intValue());
                Method entityMethod = responseBuilder.getClass().getMethod("entity", Object.class);

                Object newValue = objectMapper.treeToValue(entity, entityClazz);
                entityMethod.invoke(responseBuilder, newValue);
                Method buildMethod = responseBuilder.getClass().getMethod("build");
                return buildMethod.invoke(responseBuilder);
            } else {
                return new ObjectMapper().readValue(value, clazz);
            }
        } catch (Exception e) {
            throw new UnsupportedOperationException("return value conversion failed. the return type is " +
                    clazz.getName() + " the value is " + value);
        }
    }
}
