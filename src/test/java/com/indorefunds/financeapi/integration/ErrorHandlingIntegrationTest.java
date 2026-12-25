package com.indorefunds.financeapi.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;

class ErrorHandlingIntegrationTest extends IntegrationTestBase {

    @Test
    void unknownEndpointIsCleanJson404() throws Exception {
        mvc.perform(get("/api/does-not-exist").header("Authorization", user()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void wrongHttpMethodIs405() throws Exception {
        mvc.perform(post("/api/stocks").header("Authorization", user()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isMethodNotAllowed()).andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void errorBodiesNeverLeakStackTracesOrSql() throws Exception {
        mvc.perform(get("/api/customers/abc").header("Authorization", staff()))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(containsString("Exception"))))
                .andExpect(content().string(not(containsString("at com."))));
    }

    @Test
    void healthEndpointIsPublic() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void openApiDocumentIsPublishedAndListsTheEndpoints() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Finance REST API"))
                .andExpect(jsonPath("$.paths['/api/loans/{id}/schedule']").exists())
                .andExpect(jsonPath("$.paths['/api/stocks/{id}/prices']").exists());
    }
}
