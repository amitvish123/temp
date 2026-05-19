## Spring Gateway Service
Spring Cloud Gateway is a single entry point for microservices architecture. It provides essential features to handle routing,filtering, load balancing, security etc.,

##### Prerequisites :
 - Java 21
 - Maven 

##### Running project locally:
Import spring-gateway project to IDE


##### Configuration:

- Configure the routes in gateway-routes.yml for all the services which are running

Example:


 ```
 spring:
  cloud:
    gateway:
      routes:
        - id: user-service
          predicates: 
          	-Path=/auth/**, /user/**
          uri: http://localhost:8080
        - id: mdms-service
          predicates: 
          	-Path=/role/**, /modules/**, /resource/**
          uri: http://localhost:8081
        - id: sample-service
          predicates: Path=/sample/**
          uri: http://localhost:8089
 ```

 - If any uri to be whitelisted(uri which can be accessed without authentication and authorization), should be added in 'openendpoints' in application.properties file
 
 ```
 openendpoints = /role/_create,/user/_authenticate
 ```

- Any uri to be allowed to everyone who is authenticated (not open without authentication) - such uri should be added in 'mixedendpoints' in application.properties file

 ```
 mixedendpoints = /pf-user-service/auth/_logout
 ```
 
 
##### Key Functionalities:
 
  - Routing: Routing incoming requests to the appropriate microservices based on various criteria like path, headers, methods, and more.
  
  - Tracing: Generating correlation id and appending to request header for tracing the request.
  
  - Authenticating incoming request
  
  - Role based access control
  
  - Request enrichment 
  
  - Response enrichment


  ##### To enable CORS - while working in the dev set up:
  Goto **application.properties** file.

  Set the below variable to dev. 
  ```
  spring.profiles.active=dev
  ```
  and

  Set the allowed orgin - your frontend origin url:
  ```
  app.cors.allowed-origin=http://localhost:8080
  ```

 
