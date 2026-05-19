package org.bel.reports.util;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class QueryProcessUtil {
	
	@Autowired
	private ObjectMapper objectMapper;
	
	public String processQuery(String query, Map<String, Object> queries, Map<String, Object> requestBody) {
		String processedQuery = query;

		for (Map.Entry<String, Object> entry : requestBody.entrySet()) {
			String attr = entry.getKey();
			Object value = entry.getValue();

			String filterKey = "filter_" + attr;
			if (queries.containsKey(filterKey)) {
				String filterExpression = queries.get(filterKey).toString();
				String valueString = formatValue(value);
				String processedFilter = filterExpression.replace(":" + attr, valueString);
				processedQuery = processedQuery.replace(":filter_" + attr, processedFilter);
			} else {
				String request2QueryMap = queries.getOrDefault("request2QueryMap", "{}").toString();
				try {
					Map<String, String> queryMap = objectMapper.readValue(request2QueryMap,
							new TypeReference<Map<String, String>>() {
							});

					String placeholder = queryMap.get(attr);
					if (placeholder != null) {
						processedQuery = processedQuery.replace(placeholder, value.toString());
					}
				} catch (JsonProcessingException e) {
					throw new RuntimeException("Error processing request2QueryMap", e);
				}
			}
		}

		// Remove any remaining filter placeholders
		return processedQuery.replaceAll(":filter_\\w+", "");
	}

	private String formatValue(Object value) {
		if (value instanceof List) {
			return ((List<?>) value).stream().map(v -> "'" + v.toString() + "'").collect(Collectors.joining(", "));
		}
		return value.toString();
	}


}
