package org.bel.reports.repo;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.hibernate.query.Query;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;

@Service
public class DatabaseService {
	
	@Autowired
	private EntityManager entityManager;
	
	@Autowired
	private ObjectMapper objectMapper;
	
	public List<Map<String, Object>> executeQuery(String queryText) {
		try {
			// Construct the SQL query with json_agg and row_to_json
			String sqlQuery = String.format("SELECT json_agg(row_to_json(t)) FROM (%s) t", queryText);

			// Execute the native query
			Query query = (Query) entityManager.createNativeQuery(sqlQuery);
			Object result = query.getSingleResult();

			if (result == null) {
				// Return default response if result is null
				return Collections.singletonList(Map.of("count", 0, "value", ""));
			}

			// Parse the JSON string result into List of Maps
			return objectMapper.readValue(result.toString(), new TypeReference<List<Map<String, Object>>>() {
			});

		} catch (JsonProcessingException e) {
			throw new RuntimeException("Error processing JSON result", e);
		} catch (NoResultException e) {
			// Return default response if no results
			return Collections.singletonList(Map.of("count", 0, "value", ""));
		} catch (Exception e) {
			throw new RuntimeException("Error executing query", e);
		}
	}

}
