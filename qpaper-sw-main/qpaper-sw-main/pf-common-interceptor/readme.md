## Interceptor Library


#### Features supported

###### Logging of the below mentioned scenarios -

- Incoming http request URI, request method.
- Outgoing http request URI and response code.


###### Correlation id retrieval and forwarding -

The library takes care of retrieving the correlation id from incoming http request body or header

For an outgoing http request the correlation id is sent as a custom request header "Correlation-ID".

###### Setting the correlation id in the MDC -

Library takes care of placing the correlation id into the MDC, any custom logging done in the
application would include the correlation id in the log message.


#### Steps to integrate library to your Spring application -

- Copy jar file to .m2\repository\org\bel\interceptor\common-interceptor\0.0.1 folder


- In the pom.xml add the below dependency and replace version accordingly.

 ```
 <dependency>
       <groupId>org.bel.interceptor</groupId>
		<artifactId>common-interceptor</artifactId>
		<version>0.0.1</version>
  </dependency>
 ```


- In the main Spring application class file, add the below annotation to the class.

 ```
 @Import({InterceptorConfiguration.class})
```

- To make http requests, in your class component autowire Spring's RestTemplate.

Logging pattern to be followed - Enter these details in application.propperties
logging.pattern.console=%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %mdc - %msg%n