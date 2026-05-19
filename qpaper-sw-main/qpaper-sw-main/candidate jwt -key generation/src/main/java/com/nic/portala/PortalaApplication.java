package com.nic.portala;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.*;

import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.*;

/**
 * Portal A (NIC) - UPSC Question Contest Portal JWT Generator
 *
 * Dependencies in pom.xml:
 * <dependencies>
 *     <dependency>
 *         <groupId>org.springframework.boot</groupId>
 *         <artifactId>spring-boot-starter-web</artifactId>
 *     </dependency>
 *     <dependency>
 *         <groupId>io.jsonwebtoken</groupId>
 *         <artifactId>jjwt-api</artifactId>
 *         <version>0.12.5</version>
 *     </dependency>
 *     <dependency>
 *         <groupId>io.jsonwebtoken</groupId>
 *         <artifactId>jjwt-impl</artifactId>
 *         <version>0.12.5</version>
 *         <scope>runtime</scope>
 *     </dependency>
 *     <dependency>
 *         <groupId>io.jsonwebtoken</groupId>
 *         <artifactId>jjwt-jackson</artifactId>
 *         <version>0.12.5</version>
 *         <scope>runtime</scope>
 *     </dependency>
 * </dependencies>
 *
 * application.properties:
 * server.port=8080
 * contest.portal.url=http://localhost:8081
 */

@SpringBootApplication
@RestController
@CrossOrigin(origins = "*")
public class PortalaApplication {

	// RSA Key Pair - This will be used to sign JWTs
	private static final KeyPair KEY_PAIR = Keys.keyPairFor(SignatureAlgorithm.RS256);
	private static final PrivateKey PRIVATE_KEY = KEY_PAIR.getPrivate();
	private static final PublicKey PUBLIC_KEY = KEY_PAIR.getPublic();

	private static final String CONTEST_PORTAL_URL = "http://localhost:8081";

	// Mock candidate database
	private static final Map<String, Candidate> CANDIDATES = new HashMap<>() {{
		put("rahul.kumar@nic.in", new Candidate(
				"Rahul Kumar",
				"rahul.kumar@nic.in",
				"URN:2024UPSC10102238",
				"UPSC",
				"9876543210",
				"APPN-UPSC-2024-001",
				"ROLL-1001",
				new Date(),
				"UPSC-2024",
				2024,
				"PRELIMS",
				true,
				true
		));

		put("priya.singh@nic.in", new Candidate(
				"Priya Singh",
				"priya.singh@nic.in",
				"URN:2024UPSC10102239",
				"UPSC",
				"9876543211",
				"APPN-UPSC-2024-002",
				"ROLL-1002",
				new Date(),
				"UPSC-2024",
				2024,
				"PRELIMS",
				true,
				true
		));

		put("amit.patel@nic.in", new Candidate(
				"Amit Patel",
				"amit.patel@nic.in",
				"URN:2024UPSC10102240",
				"UPSC",
				"9876543212",
				"APPN-UPSC-2024-003",
				"ROLL-1003",
				new Date(),
				"UPSC-2024",
				2024,
				"MAINS",
				true,
				false   // Not eligible for contest
		));

		put("neha.verma@nic.in", new Candidate(
				"Neha Verma",
				"neha.verma@nic.in",
				"URN:2024NEET10202341",
				"UPSC",
				"9876543213",
				"APPN-UPSC-2024-004",
				"ROLL-1004",
				new Date(),
				"UPSC-2024",
				2024,
				"QUALIFICATION",
				true,
				true
		));
	}};

	public static void main(String[] args) {
		SpringApplication.run(PortalaApplication.class, args);
		System.out.println("\n==========================================================");
		System.out.println("🏛️  PORTAL A (NIC) - UPSC Contest Portal JWT Generator");
		System.out.println("==========================================================");
		System.out.println("Portal A Started on: http://localhost:8080");
		System.out.println("Contest Portal URL:  " + CONTEST_PORTAL_URL);
		System.out.println("==========================================================");
		System.out.println("\n📋 Available Endpoints:");
		System.out.println("  GET  /candidates           - List all candidates");
		System.out.println("  GET  /generate-jwt         - Generate JWT for candidate");
		System.out.println("  GET  /redirect             - Generate JWT & redirect URL");
		System.out.println("  GET  /public-key           - Get public key for verification");
		System.out.println("  POST /validate-token       - Validate a JWT token");
		System.out.println("\n🔑 Public Key (Share with Contest Portal):");
		System.out.println(formatPublicKey(PUBLIC_KEY));
		System.out.println("==========================================================\n");
	}

	/**
	 * Get all candidates (for testing)
	 */
	@GetMapping("/candidates")
	public Map<String, Object> getCandidates() {
		return Map.of(
				"status", "success",
				"message", "Available test candidates",
				"candidates", CANDIDATES.values(),
				"note", "Use these emails to generate JWTs"
		);
	}

	/**
	 * Generate JWT for a candidate
	 * URL: /generate-jwt?email=rahul.kumar@nic.in
	 */
	@GetMapping("/generate-jwt")
	public Map<String, Object> generateJwtForCandidate(@RequestParam String email) {
		Candidate candidate = CANDIDATES.get(email);
		if (candidate == null) {
			return Map.of(
					"status", "error",
					"message", "Candidate not found with email: " + email,
					"availableEmails", CANDIDATES.keySet()
			);
		}

		String token = generateJWT(candidate);

		return Map.of(
				"status", "success",
				"message", "JWT generated successfully",
				"candidate", candidate,
				"jwt", token,
				"expiresIn", "30 minutes",
				"usage", Map.of(
						"header", "Authorization: Bearer " + token,
						"cookie", "PORTAL_A_JWT=" + token,
						"queryParam", "?token=" + token
				)
		);
	}

	/**
	 * Generate JWT and return redirect URL
	 * URL: /redirect?email=rahul.kumar@nic.in
	 */
	@GetMapping("/redirect")
	public Map<String, Object> redirectToContestPortal(@RequestParam String email) {

		Candidate candidate = CANDIDATES.get(email);
		if (candidate == null) {
			return Map.of(
					"status", "error",
					"message", "Candidate not found"
			);
		}

		String token = generateJWT(candidate);
		String redirectUrl = CONTEST_PORTAL_URL + "/auth/callback?token=" + token;

		return Map.of(
				"status", "success",
				"message", "JWT generated successfully",
				"candidate", Map.ofEntries(
						Map.entry("name", candidate.name),
						Map.entry("email", candidate.email),
						Map.entry("urn", candidate.urn),
						Map.entry("exam", candidate.exam),
						Map.entry("examYear", candidate.examYear),
						Map.entry("examStage", candidate.examStage),
						Map.entry("examIdentifier", candidate.examIdentifier),
						Map.entry("examDate", candidate.examDate),
						Map.entry("applicationNumber", candidate.applnNum),
						Map.entry("rollNumber", candidate.rollNum),
						Map.entry("phoneNumber", candidate.phNum),
						Map.entry("isRegistered", candidate.isRegistered),
						Map.entry("contestEligible", candidate.contestEligible)
				),
				"jwt", token,
				"redirectUrl", redirectUrl,
				"instructions", "Redirect user to: " + redirectUrl
		);
	}

	/**
	 * Get public key (Contest Portal will use this to verify JWTs)
	 */
	@GetMapping("/public-key")
	public Map<String, Object> getPublicKey() {
		return Map.of(
				"status", "success",
				"publicKey", formatPublicKey(PUBLIC_KEY),
				"format", "PEM",
				"algorithm", "RS256",
				"usage", "Use this public key in Contest Portal's JwtConfig"
		);
	}

	/**
	 * Validate token (for testing)
	 */
	@PostMapping("/validate-token")
	public Map<String, Object> validateToken(@RequestBody Map<String, String> request) {
		try {
			String token = request.get("token");
			if (token == null || token.isEmpty()) {
				return Map.of("status", "error", "message", "Token is required");
			}

			var claims = Jwts.parser()
					.verifyWith(PUBLIC_KEY)
					.build()
					.parseSignedClaims(token)
					.getPayload();

			return Map.of(
					"status", "success",
					"message", "Token is valid",
					"claims", Map.ofEntries(
							Map.entry("name", claims.get("name")),
							Map.entry("email", claims.get("email")),
							Map.entry("urn", claims.get("urn")),
							Map.entry("exam", claims.get("exam")),
							Map.entry("exam_year", claims.get("exam_year")),
							Map.entry("exam_stage", claims.get("exam_stage")),
							Map.entry("is_registered", claims.get("is_registered")),
							Map.entry("contest_eligible", claims.get("contest_eligible")),
							Map.entry("issuer", claims.getIssuer()),
							Map.entry("audience", claims.getAudience()),
							Map.entry("issuedAt", claims.getIssuedAt()),
							Map.entry("expiration", claims.getExpiration())
					)
			);
		} catch (Exception e) {
			return Map.of(
					"status", "error",
					"message", "Invalid token: " + e.getMessage()
			);
		}
	}

	/**
	 * Generate JWT token for a candidate
	 */
	private String generateJWT(Candidate candidate) {

		long nowMillis = System.currentTimeMillis();
		Date now = new Date(nowMillis);

		// 30 days validity
		Date expiry = new Date(nowMillis + (30L * 24 * 60 * 60 * 1000));

		return Jwts.builder()
				.issuer("NIC")
				.audience().add("upsc-qn-contest-portal").and()

				// Identity
				.claim("name", candidate.name)
				.claim("email", candidate.email)
				.claim("urn", candidate.urn)

				// Exam core
				.claim("exam", candidate.exam)
				.claim("exam_year", candidate.examYear)
				.claim("exam_stage", candidate.examStage)
				.claim("exam_identifier", candidate.examIdentifier)
				.claim("exam_date", candidate.examDate)
				// Application details
				.claim("application_number", candidate.applnNum)
				.claim("roll_number", candidate.rollNum)
				.claim("phone_number", candidate.phNum)

				// Flags
				.claim("is_registered", candidate.isRegistered)
				.claim("contest_eligible", candidate.contestEligible)

				.issuedAt(now)
				.expiration(expiry)
				.id(UUID.randomUUID().toString())
				.signWith(PRIVATE_KEY)
				.compact();
	}

	/**
	 * Format public key to PEM format
	 */
	private static String formatPublicKey(PublicKey publicKey) {
		byte[] encoded = publicKey.getEncoded();
		String base64 = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(encoded);
		return "-----BEGIN PUBLIC KEY-----\n" + base64 + "\n-----END PUBLIC KEY-----";
	}

	/**
	 * Candidate model
	 */
	static class Candidate {
		public String name;
		public String email;
		public String urn;
		private String phNum;
		private String applnNum;
		private  String rollNum;
		private Date examDate;
		private String examIdentifier;
		public String exam;
		public int examYear;
		public String examStage;
		public boolean isRegistered;
		public boolean contestEligible;

		public Candidate(String name, String email, String urn, String exam,String phNum,String applnNum,String rollNum,Date examDate,String examIdentifier,
						 int examYear, String examStage, boolean isRegistered, boolean contestEligible) {
			this.name = name;
			this.email = email;
			this.urn = urn;
			this.phNum = phNum;
			this.applnNum = applnNum;
			this.rollNum = rollNum;
			this.examDate = examDate;
			this.examIdentifier = examIdentifier;
			this.exam = exam;
			this.examYear = examYear;
			this.examStage = examStage;
			this.isRegistered = isRegistered;
			this.contestEligible = contestEligible;
		}
	}
}

/*
==========================================================
📝 CURL COMMANDS FOR TESTING
==========================================================

1. GET ALL CANDIDATES
----------------------
curl --location 'http://localhost:8080/candidates'


2. GENERATE JWT FOR ELIGIBLE CANDIDATE (UPSC)
----------------------------------------------
curl --location 'http://localhost:8080/generate-jwt?email=rahul.kumar@nic.in'


3. GENERATE JWT FOR ELIGIBLE CANDIDATE (NEET)
----------------------------------------------
curl --location 'http://localhost:8080/generate-jwt?email=neha.verma@nic.in'


4. GENERATE JWT FOR NON-ELIGIBLE CANDIDATE
-------------------------------------------
curl --location 'http://localhost:8080/generate-jwt?email=amit.patel@nic.in'


5. GET REDIRECT URL WITH JWT
-----------------------------
curl --location 'http://localhost:8080/redirect?email=rahul.kumar@nic.in'


6. GET PUBLIC KEY
-----------------
curl --location 'http://localhost:8080/public-key'


7. VALIDATE A JWT TOKEN
------------------------
curl --location 'http://localhost:8080/validate-token' \
--header 'Content-Type: application/json' \
--data '{
    "token": "YOUR_JWT_TOKEN_HERE"
}'


==========================================================
🧪 TESTING WITH CONTEST PORTAL
==========================================================

Step 1: Get JWT token
----------------------
curl 'http://localhost:8080/generate-jwt?email=rahul.kumar@nic.in'

Copy the "jwt" value from response.


Step 2: Use JWT in Contest Portal APIs
---------------------------------------

A. Get Key Answers (with Authorization header)
curl --location 'http://localhost:8081/api/candidate/key-answers' \
--header 'Authorization: Bearer YOUR_JWT_TOKEN' \
--header 'Content-Type: application/json' \
--data '{
    "set": "A"
}'

B. Create Draft Contest
curl --location 'http://localhost:8081/api/candidate/contests/draft' \
--header 'Authorization: Bearer YOUR_JWT_TOKEN' \
--header 'Content-Type: application/json' \
--data '{
    "masterQnCode": "UPSC_2024_001",
    "reason": "The answer key shows option A, but based on NCERT...",
    "candidateOption": "B",
    "source": "NCERT Class 12",
    "author": "R.S. Sharma"
}'

C. Get Draft Contests
curl --location 'http://localhost:8081/api/candidate/contests/list' \
--header 'Authorization: Bearer YOUR_JWT_TOKEN' \
--header 'Content-Type: application/json'

D. Final Submit Contests
curl --location 'http://localhost:8081/api/candidate/contests/submit' \
--header 'Authorization: Bearer YOUR_JWT_TOKEN' \
--header 'Content-Type: application/json' \
--data '{
    "contests": [
        {
            "id": 1,
            "candidateOption": "B",
            "reason": "Updated reason with more evidence"
        }
    ]
}'


==========================================================
🔑 JWT TOKEN CLAIMS
==========================================================

The JWT contains these claims:
{
  "iss": "NIC",
  "aud": ["upsc-qn-contest-portal"],
  "name": "Rahul Kumar",
  "email": "rahul.kumar@nic.in",
  "urn": "URN:2024UPSC10102238",
  "exam": "UPSC",
  "exam_year": 2024,
  "exam_stage": "PRELIMS",
  "is_registered": true,
  "contest_eligible": true,
  "iat": 1736500000,
  "exp": 1736501800,
  "jti": "unique-jwt-id"
}


==========================================================
📊 TEST CANDIDATES
==========================================================

1. Rahul Kumar (UPSC - Eligible)
   Email: rahul.kumar@nic.in
   URN: URN:2024UPSC10102238
   Exam: UPSC 2024
   Contest Eligible: ✅ YES

2. Priya Singh (UPSC - Eligible)
   Email: priya.singh@nic.in
   URN: URN:2024UPSC10102239
   Exam: UPSC 2024
   Contest Eligible: ✅ YES

3. Amit Patel (UPSC - NOT Eligible)
   Email: amit.patel@nic.in
   URN: URN:2024UPSC10102240
   Exam: UPSC 2024 (MAINS)
   Contest Eligible: ❌ NO

4. Neha Verma (NEET - Eligible)
   Email: neha.verma@nic.in
   URN: URN:2024NEET10202341
   Exam: NEET 2024
   Contest Eligible: ✅ YES


==========================================================
🚀 QUICK START TESTING FLOW
==========================================================

1. Start Portal A (NIC):
   mvn spring-boot:run

2. Start Contest Portal:
   mvn spring-boot:run -Dserver.port=8081

3. Get JWT:
   curl 'http://localhost:8080/generate-jwt?email=rahul.kumar@nic.in'

4. Copy JWT from response

5. Test Contest Portal with JWT:
   curl --location 'http://localhost:8081/api/candidate/key-answers' \
   --header 'Authorization: Bearer PASTE_JWT_HERE' \
   --header 'Content-Type: application/json' \
   --data '{"set": "A"}'

==========================================================
*/