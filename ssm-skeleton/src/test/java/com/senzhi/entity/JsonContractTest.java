package com.senzhi.entity;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Assert;
import org.junit.Test;

public class JsonContractTest {
    @Test
    public void expertQuestionKeepsQIdContract() throws Exception {
        ExpertQuestion question = new ExpertQuestion();
        question.setQId(7);
        String json = new ObjectMapper().writeValueAsString(question);
        Assert.assertTrue(json.contains("\"qId\":7"));
        Assert.assertFalse(json.contains("\"qid\""));
    }
}
