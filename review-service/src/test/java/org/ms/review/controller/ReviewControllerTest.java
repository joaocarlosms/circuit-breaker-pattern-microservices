package org.ms.review.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:review-test")
class ReviewControllerTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void createsReviewAndListsItByProduct() throws Exception {
        mvc.perform(post("/reviews").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productId": 100, "author": "Ana", "rating": 5, "comment": "Great"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.createdAt").isString());
        mvc.perform(post("/reviews").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productId": 200, "author": "Bia", "rating": 2}"""))
                .andExpect(status().isCreated());

        mvc.perform(get("/reviews").param("productId", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].author").value("Ana"))
                .andExpect(jsonPath("$[0].rating").value(5));
    }

    @Test
    void rejectsRatingOutOfRange() throws Exception {
        mvc.perform(post("/reviews").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"productId": 1, "author": "Ana", "rating": 6}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returns404ForUnknownReview() throws Exception {
        mvc.perform(get("/reviews/99999")).andExpect(status().isNotFound());
    }
}
