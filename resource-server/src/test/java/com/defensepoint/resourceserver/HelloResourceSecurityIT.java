package com.defensepoint.resourceserver;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.http.MediaType.TEXT_PLAIN_VALUE;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class HelloResourceSecurityIT {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void helloAll_isPublic() throws Exception {
        mockMvc.perform(get("/hello/all"))
                .andExpect(status().isOk())
                .andExpect(content().string("Hello All"));
    }

    @Test
    void helloUser_requiresAuth() throws Exception {
        mockMvc.perform(get("/hello/user"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void helloUser_withJwt_isOk() throws Exception {
        SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor token = jwt().jwt(jwt -> {
            jwt.claim("iss", "https://demo.point-iam.com/auth/realms/interview");
            jwt.subject("123");
        });
        mockMvc.perform(get("/hello/user").with(token))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(TEXT_PLAIN_VALUE))
                .andExpect(content().string("Hello User"));
    }
}
