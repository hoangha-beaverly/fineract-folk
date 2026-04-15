/**
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements. See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership. The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.fineract.infrastructure.core.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.ws.rs.core.MultivaluedHashMap;
import jakarta.ws.rs.core.MultivaluedMap;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ApiParameterHelperTest {

    // ---------------- COMMAND ID ----------------

    @Test
    void shouldReturnCommandId_whenValid() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
        params.add("commandId", "123");

        assertEquals(123L, ApiParameterHelper.commandId(params));
    }

    @Test
    void shouldReturnNullCommandId_whenMissing() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();

        assertNull(ApiParameterHelper.commandId(params));
    }

    @Test
    void shouldReturnNullCommandId_whenInvalid() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
        params.add("commandId", "abc");

        assertNull(ApiParameterHelper.commandId(params));
    }

    // ---------------- FIELDS ----------------

    @Test
    void shouldExtractFields_whenValid() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
        params.add("fields", "id,name,description");

        Set<String> fields = ApiParameterHelper.extractFieldsForResponseIfProvided(params);

        assertEquals(3, fields.size());
        assertTrue(fields.contains("id"));
        assertTrue(fields.contains("name"));
        assertTrue(fields.contains("description"));
    }

    @Test
    void shouldReturnEmptyFields_whenEmpty() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
        params.add("fields", "");

        Set<String> fields = ApiParameterHelper.extractFieldsForResponseIfProvided(params);

        assertTrue(fields.isEmpty());
    }

    @Test
    void shouldReturnEmptyFields_whenMissing() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();

        Set<String> fields = ApiParameterHelper.extractFieldsForResponseIfProvided(params);

        assertTrue(fields.isEmpty());
    }

    // ---------------- BOOLEAN FLAGS ----------------

    @Test
    void shouldReturnTrue_whenTemplateTrue() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
        params.add("template", "true");

        assertTrue(ApiParameterHelper.template(params));
    }

    @Test
    void shouldReturnFalse_whenTemplateFalse() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
        params.add("template", "false");

        assertFalse(ApiParameterHelper.template(params));
    }

    @Test
    void shouldReturnFalse_whenTemplateMissing() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();

        assertFalse(ApiParameterHelper.template(params));
    }

    @Test
    void shouldReturnFalse_whenBooleanInvalid() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
        params.add("template", "random");

        assertFalse(ApiParameterHelper.template(params));
    }

    @Test
    void shouldHandleMakerCheckerableFlag() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
        params.add("makerCheckerable", "false");

        assertFalse(ApiParameterHelper.makerCheckerable(params));
    }

    // ---------------- LOCALE ----------------

    @Test
    void shouldExtractLocale_whenValid() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
        params.add("locale", "en");

        assertNotNull(ApiParameterHelper.extractLocale(params));
    }

    @Test
    void shouldReturnNullLocale_whenMissing() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();

        assertNull(ApiParameterHelper.extractLocale(params));
    }

    // ---------------- INTEGRATION SCENARIO ----------------

    @Test
    void shouldHandleMultipleParametersTogether() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
        params.add("commandId", "999");
        params.add("template", "true");
        params.add("fields", "id,name");

        assertEquals(999L, ApiParameterHelper.commandId(params));
        assertTrue(ApiParameterHelper.template(params));

        Set<String> fields = ApiParameterHelper.extractFieldsForResponseIfProvided(params);
        assertEquals(2, fields.size());
    }

    // ---------------- PAGINATION (OFFSET) ----------------

    @Test
    void shouldReturnDefaultOffset_whenMissing() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
        assertEquals(0, ApiParameterHelper.offset(params));
    }

    @Test
    void shouldReturnValidOffset_whenProvided() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
        params.add("offset", "10");
        assertEquals(10, ApiParameterHelper.offset(params));
    }

    @Test
    void shouldHandleNegativeOffset() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
        params.add("offset", "-5");
        assertEquals(0, ApiParameterHelper.offset(params));
    }

    @Test
    void shouldHandleInvalidOffset() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
        params.add("offset", "abc");
        assertEquals(0, ApiParameterHelper.offset(params));
    }

    // ---------------- LIMIT ----------------

    @Test
    void shouldReturnDefaultLimit_whenMissing() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
        assertEquals(200, ApiParameterHelper.limit(params));
    }

    @Test
    void shouldReturnValidLimit_whenProvided() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
        params.add("limit", "50");
        assertEquals(50, ApiParameterHelper.limit(params));
    }

    @Test
    void shouldHandleNegativeLimit() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
        params.add("limit", "-10");
        assertEquals(200, ApiParameterHelper.limit(params));
    }

    @Test
    void shouldHandleInvalidLimit() {
        MultivaluedMap<String, String> params = new MultivaluedHashMap<>();
        params.add("limit", "xyz");
        assertEquals(200, ApiParameterHelper.limit(params));
    }
}
