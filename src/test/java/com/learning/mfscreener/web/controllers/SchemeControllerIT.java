package com.learning.mfscreener.web.controllers;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.learning.mfscreener.common.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;

class SchemeControllerIT extends AbstractIntegrationTest {

    @Test
    void fetchSchemes() throws Exception {
        this.mockMvc
                .perform(get("/api/scheme/{schemeName}", "sbi small cap").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, is(MediaType.APPLICATION_JSON_VALUE)))
                .andExpect(jsonPath("$.size()", is(4)))
                .andExpect(jsonPath("$[*].schemeId", contains(125494, 125495, 125496, 125497)));
    }

    @Test
    @Transactional
    @Sql(
            statements =
                    """
                    insert into mf_scheme (scheme_id, fund_house, scheme_name) values
                        (900002, 'Example Fund House', 'Example Bond Scheme'),
                        (900001, 'Example Fund House', 'Example Equity Scheme'),
                        (900003, 'Other Fund House', 'Example Fund Equity Scheme');
                    """)
    void fetchSchemesByFundName() throws Exception {
        this.mockMvc
                .perform(get("/api/scheme/fund/{fundName}", "example fund").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, is(MediaType.APPLICATION_JSON_VALUE)))
                .andExpect(jsonPath("$[*].schemeId", contains(900001, 900002)))
                .andExpect(jsonPath("$[*].schemeName", contains("Example Equity Scheme", "Example Bond Scheme")));
    }
}
