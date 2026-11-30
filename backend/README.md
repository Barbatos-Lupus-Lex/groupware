# backend

Spring Boot 4.1 / WAR / 외장 Tomcat 11 전용 모듈입니다.
외장 톰캣을 사용하는 방식에서는 `main()`이 없으므로 IntelliJ의 Spring Boot 실행 할 때 내장된 톰캣 서버로는 어플리케이션을 띄울 수 없습니다.

## 준비물

- Amazon Corretto 21
- Apache Tomcat 11.0.x

## 빌드

    ./mvnw clean package

결과물: `target/backend.war`

## 실행

`target/backend.war`를 Tomcat의 `webapps/`에 복사한 뒤 Tomcat을 실행합니다.
확인: `http://localhost:8080/backend/api/health` → `ok`
