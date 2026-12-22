package com.senzhi.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.senzhi.common.result.BusinessException;
import com.senzhi.entity.KnowledgeRelation;
import com.senzhi.repository.KnowledgeGraphRepository;
import com.senzhi.repository.Neo4jClient;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.io.InputStream;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Base64;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

/** 显式开启的本地集成测试。真实图数据库中仅使用可回滚事务。 */
public class KnowledgeGraphTest {
    private final KnowledgeGraphService service = new KnowledgeGraphService();

    @Test public void conflictingFiltersAreRejectedBeforeQuery() {
        try { service.graph("4","2","",true); fail(); }
        catch (BusinessException ex) { assertEquals(400,ex.getCode()); }
    }

    @Test public void generatedNodesCannotBeEditedAsKnowledge() {
        try { service.save(null,1,"TAXON","测试",2,"ENTITY","测试"); fail(); }
        catch (BusinessException ex) { assertEquals(400,ex.getCode()); }
    }

    private HttpURLConnection connect(String url,String verb,String auth) throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection(Proxy.NO_PROXY);
        c.setRequestMethod(verb);
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(2000); c.setReadTimeout(15000);
        c.setRequestProperty("Content-Type","application/json");
        c.setRequestProperty("Accept","application/json");
        c.setRequestProperty("Authorization",auth);
        return c;
    }

    @Test public void localRelationsRollback() throws Exception {
        assumeTrue("true".equals(System.getenv("SENZHI_TEST_GRAPH")));
        String password=System.getenv("SENZHI_NEO4J_PASSWORD");
        if (password==null) password=new String(Files.readAllBytes(Paths.get(System.getenv("LOCALAPPDATA"),
                "SenzhiGraphLocal","neo4j-password.txt")),StandardCharsets.UTF_8).trim();
        String auth="Basic "+Base64.getEncoder().encodeToString(("neo4j:"+password).getBytes(StandardCharsets.UTF_8));
        String url="http://127.0.0.1:7474/db/neo4j/query/v2/tx";
        HttpURLConnection begin=connect(url,"POST",auth);
        begin.setDoOutput(true);
        try(java.io.OutputStream out=begin.getOutputStream()){
            out.write("{\"statement\":\"RETURN 1\"}".getBytes(StandardCharsets.UTF_8));
        }
        String id;
        try(InputStream in=begin.getInputStream()){
            id=new ObjectMapper().readTree(in).path("transaction").path("id").asText();
        }
        assertTrue(id.matches("[a-zA-Z0-9_-]+"));
        String tx=url+"/"+id;
        try {
            Neo4jClient client=new Neo4jClient();
            ReflectionTestUtils.setField(client,"url",tx);
            ReflectionTestUtils.setField(client,"user","neo4j");
            KnowledgeGraphRepository repository=new KnowledgeGraphRepository();
            ReflectionTestUtils.setField(repository,"db",client);
            ReflectionTestUtils.setField(service,"repository",repository);
            assertFalse(service.entities("HABITAT","山地森林").isEmpty());
            assertNotNull(service.detail(2).get("entity"));
            assertEquals(2,((java.util.Collection<?>)service.graph("S4","E2","",false).get("nodes")).size());
            KnowledgeRelation r=service.save(null,4,"SPECIES","测试关系",1,"ENTITY","集成测试");
            assertNotNull(r.getRelationId());
            try { service.save(null,4,"SPECIES","测试关系",1,"ENTITY","集成测试"); fail(); }
            catch (BusinessException ex) { assertEquals(409,ex.getCode()); }
            KnowledgeRelation edited=service.save(r.getRelationId(),4,"SPECIES","变更关系",2,"ENTITY","集成测试");
            assertEquals(r.getRelationId(),edited.getRelationId());
            assertEquals("变更关系",edited.getRelationType());
            service.delete(edited.getRelationId());
        } finally {
            HttpURLConnection rollback=connect(tx,"DELETE",auth);
            assertEquals(2,rollback.getResponseCode()/100);
            rollback.disconnect();
        }
    }
}
