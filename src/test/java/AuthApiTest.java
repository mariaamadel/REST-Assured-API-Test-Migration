import io.restassured.http.ContentType;
import org.junit.Test;

import java.io.File;

import static io.restassured.RestAssured.given;

/**
 * Proof of concept for the SyncSphere registration endpoint.
 * It sends one POST request in REST Assured BDD style and stops there:
 * there is no assertion on the response yet, by design.
 */
public class AuthApiTest {

    @Test
    public void registerAccount() {
        // The request body is read from the payload file the API team supplied, so the test data lives in one place.
        File payload = new File("src/main/resources/sample_payload.json");

        given()
            // Base URI: every request in this test is sent to the SyncSphere API host.
            .baseUri("https://api.syncsphere.com")
            // Content-Type: tells the API that the body being sent is JSON.
            .contentType(ContentType.JSON)
            // Query parameters are key-value pairs at the end of a URL used to filter returned data, compared to SQL WHERE clauses.
            // Here the role parameter asks the API to treat the registration as an admin role account.
            .queryParam("role", "admin")
            // Body: the contents of sample_payload.json are attached as the request body.
            .body(payload)
        .when()
            // POST to the registration resource, because registering creates a new account.
            .post("/v1/auth/register")
        .then();

        // No assertion is added here on purpose. The goal of this proof of concept is to show that the
        // request is configured and sent; assertions come in the next iteration.
    }
}
