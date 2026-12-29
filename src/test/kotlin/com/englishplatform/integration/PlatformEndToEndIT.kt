package com.englishplatform.integration

import io.quarkus.test.common.QuarkusTestResource
import io.quarkus.test.junit.QuarkusTest
import io.restassured.RestAssured.given
import io.restassured.http.ContentType
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.greaterThanOrEqualTo
import org.hamcrest.Matchers.hasItem
import org.hamcrest.Matchers.notNullValue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.YearMonth
import java.time.temporal.ChronoUnit

@QuarkusTest
@QuarkusTestResource(PostgresTestResource::class)
class PlatformEndToEndIT {

    @Test
    fun `full lifecycle validates conflicts, credits, late cancellation, idempotent webhook, portal, and audit trail`() {
        // 1. Register student
        val studentId = given()
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "fullName": "Lucas Ferreira",
                  "email": "lucas.ferreira@example.com",
                  "phone": "+5511988887777",
                  "cefrLevel": "B1",
                  "learningGoal": "BUSINESS",
                  "timezone": "America/Sao_Paulo",
                  "preferredChannel": "MEET"
                }
                """.trimIndent(),
            )
            .`when`()
            .post("/api/v1/students")
            .then()
            .statusCode(201)
            .body("status", equalTo("ACTIVE"))
            .extract()
            .path<String>("id")

        // 2. Create 2-credit package contract
        val contractId = given()
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "type": "CREDIT_PACKAGE",
                  "totalCredits": 2,
                  "priceAmount": 300.00,
                  "currency": "BRL"
                }
                """.trimIndent(),
            )
            .`when`()
            .post("/api/v1/students/$studentId/contracts")
            .then()
            .statusCode(201)
            .body("remainingCredits", equalTo(2))
            .extract()
            .path<String>("id")

        // 3. Schedule lesson 1 (48h from now) -> consumes 1 credit
        val slot1Start = Instant.now().plus(48, ChronoUnit.HOURS).truncatedTo(ChronoUnit.MINUTES)
        val lesson1Id = given()
            .contentType(ContentType.JSON)
            .header("X-Timezone", "America/Sao_Paulo")
            .body(
                """
                {
                  "studentId": "$studentId",
                  "contractId": "$contractId",
                  "startUtc": "$slot1Start",
                  "durationMinutes": 60,
                  "meetingUrl": "https://meet.google.com/eng-001"
                }
                """.trimIndent(),
            )
            .`when`()
            .post("/api/v1/lessons")
            .then()
            .statusCode(201)
            .body("status", equalTo("SCHEDULED"))
            .body("displayTimezone", equalTo("America/Sao_Paulo"))
            .body("creditConsumed", equalTo(true))
            .extract()
            .path<String>("id")

        // 4. Overlapping lesson -> HTTP 409 TIME_SLOT_CONFLICT
        val overlapStart = slot1Start.plus(30, ChronoUnit.MINUTES)
        given()
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "studentId": "$studentId",
                  "contractId": "$contractId",
                  "startUtc": "$overlapStart",
                  "durationMinutes": 60
                }
                """.trimIndent(),
            )
            .`when`()
            .post("/api/v1/lessons")
            .then()
            .statusCode(409)
            .body("code", equalTo("TIME_SLOT_CONFLICT"))

        // 5. Schedule lesson 2 (5h from now -> within late-cancellation window) -> consumes last credit (0 left)
        val slot2Start = Instant.now().plus(5, ChronoUnit.HOURS).truncatedTo(ChronoUnit.MINUTES)
        val lesson2Id = given()
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "studentId": "$studentId",
                  "contractId": "$contractId",
                  "startUtc": "$slot2Start",
                  "durationMinutes": 60
                }
                """.trimIndent(),
            )
            .`when`()
            .post("/api/v1/lessons")
            .then()
            .statusCode(201)
            .extract()
            .path<String>("id")

        // 6. Attempt lesson 3 with 0 remaining credits -> HTTP 422 INSUFFICIENT_CREDITS
        val slot3Start = Instant.now().plus(96, ChronoUnit.HOURS).truncatedTo(ChronoUnit.MINUTES)
        given()
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "studentId": "$studentId",
                  "contractId": "$contractId",
                  "startUtc": "$slot3Start",
                  "durationMinutes": 60
                }
                """.trimIndent(),
            )
            .`when`()
            .post("/api/v1/lessons")
            .then()
            .statusCode(422)
            .body("code", equalTo("INSUFFICIENT_CREDITS"))

        // 7. Late cancellation of lesson 2 (< 24h) -> CANCELLED_LATE, no refund
        given()
            .contentType(ContentType.JSON)
            .body("""{"reason": "Last minute meeting"}""")
            .`when`()
            .post("/api/v1/lessons/$lesson2Id/cancel")
            .then()
            .statusCode(200)
            .body("status", equalTo("CANCELLED_LATE"))

        // 8. On-time cancellation of lesson 1 (48h) -> CANCELLED_ON_TIME, credit refunded -> 1 credit remaining
        given()
            .contentType(ContentType.JSON)
            .body("""{"reason": "Rescheduling next week"}""")
            .`when`()
            .post("/api/v1/lessons/$lesson1Id/cancel")
            .then()
            .statusCode(200)
            .body("status", equalTo("CANCELLED_ON_TIME"))

        // Verify credit ledger recorded consumption + refund atomically
        given()
            .`when`()
            .get("/api/v1/billing/students/$studentId/ledger")
            .then()
            .statusCode(200)
            .body("size()", equalTo(3))

        // 9. Generate invoice & settle via idempotent payment webhook twice
        val currentMonth = YearMonth.now().toString()
        val invoiceId = given()
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "contractId": "$contractId",
                  "referenceMonth": "$currentMonth"
                }
                """.trimIndent(),
            )
            .`when`()
            .post("/api/v1/billing/invoices")
            .then()
            .statusCode(201)
            .body("status", equalTo("PENDING"))
            .extract()
            .path<String>("id")

        val webhookPayload = """
            {
              "idempotencyKey": "wh_pix_e2e_001",
              "provider": "pix-gateway",
              "invoiceId": "$invoiceId",
              "paymentProofUrl": "https://pix.example.com/receipt/001"
            }
        """.trimIndent()

        given()
            .contentType(ContentType.JSON)
            .body(webhookPayload)
            .`when`()
            .post("/api/v1/webhooks/payments")
            .then()
            .statusCode(200)
            .body("duplicateIgnored", equalTo(false))
            .body("invoice.status", equalTo("PAID"))

        // Replay exact same webhook -> idempotently ignored
        given()
            .contentType(ContentType.JSON)
            .body(webhookPayload)
            .`when`()
            .post("/api/v1/webhooks/payments")
            .then()
            .statusCode(200)
            .body("duplicateIgnored", equalTo(true))
            .body("invoice.status", equalTo("PAID"))

        // 10. Monthly revenue report reflects paid invoice
        given()
            .queryParam("month", currentMonth)
            .queryParam("currency", "BRL")
            .`when`()
            .get("/api/v1/billing/reports/monthly")
            .then()
            .statusCode(200)
            .body("totalPaid", equalTo(300.0f))

        // 11. Curriculum material, homework workflow, and skill assessment timeline
        val materialId = given()
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "title": "Negotiation Vocabulary Pack",
                  "type": "VOCABULARY",
                  "resourceUrl": "https://materials.example.com/negotiation.pdf",
                  "cefrLevel": "B1",
                  "tags": ["business", "negotiation"]
                }
                """.trimIndent(),
            )
            .`when`()
            .post("/api/v1/curriculum/materials")
            .then()
            .statusCode(201)
            .extract()
            .path<String>("id")

        val assignmentId = given()
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "studentId": "$studentId",
                  "materialId": "$materialId",
                  "title": "Prepare 5 negotiation phrases",
                  "instructions": "Use conditional forms"
                }
                """.trimIndent(),
            )
            .`when`()
            .post("/api/v1/curriculum/assignments")
            .then()
            .statusCode(201)
            .body("status", equalTo("PENDING"))
            .extract()
            .path<String>("id")

        given()
            .contentType(ContentType.JSON)
            .body("""{"submissionNotes": "Uploaded phrases"}""")
            .`when`()
            .post("/api/v1/curriculum/assignments/$assignmentId/submit")
            .then()
            .statusCode(200)
            .body("status", equalTo("SUBMITTED"))

        given()
            .contentType(ContentType.JSON)
            .body("""{"teacherFeedback": "Natural phrasing!"}""")
            .`when`()
            .post("/api/v1/curriculum/assignments/$assignmentId/review")
            .then()
            .statusCode(200)
            .body("status", equalTo("REVIEWED"))

        given()
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "studentId": "$studentId",
                  "skill": "SPEAKING",
                  "score": 8.5,
                  "rubricNotes": "Confident business roleplay"
                }
                """.trimIndent(),
            )
            .`when`()
            .post("/api/v1/assessments")
            .then()
            .statusCode(201)

        given()
            .`when`()
            .get("/api/v1/assessments/students/$studentId/timeline")
            .then()
            .statusCode(200)
            .body("entries.size()", equalTo(1))

        // 12. Student Portal aggregates credits, assignments, materials, and financial history
        given()
            .`when`()
            .get("/api/v1/portal/students/$studentId")
            .then()
            .statusCode(200)
            .body("student.id", equalTo(studentId))
            .body("totalRemainingCredits", equalTo(1))
            .body("assignments.size()", equalTo(1))
            .body("materials.size()", greaterThanOrEqualTo(1))
            .body("financialHistory.size()", equalTo(1))

        // 13. Audit trail captured payment confirmation, credit adjustments, and duplicate webhook
        given()
            .`when`()
            .get("/api/v1/audit/logs")
            .then()
            .statusCode(200)
            .body("action", hasItem("PAYMENT_CONFIRMED"))
            .body("action", hasItem("WEBHOOK_DUPLICATE_IGNORED"))
            .body("action", hasItem("CREDIT_BALANCE_ADJUSTMENT"))
            .body("[0].id", notNullValue())

        // 14. Storage presigned upload & download tickets for S3 materials and payment proofs
        val objectKey = given()
            .contentType(ContentType.JSON)
            .body(
                """
                {
                  "category": "MATERIALS",
                  "fileName": "speaking-rubric.pdf",
                  "contentType": "application/pdf",
                  "fileSizeBytes": 204800
                }
                """.trimIndent(),
            )
            .`when`()
            .post("/api/v1/storage/presigned-upload")
            .then()
            .statusCode(201)
            .body("uploadUrl", notNullValue())
            .body("resourceUrl", notNullValue())
            .extract()
            .path<String>("objectKey")

        given()
            .queryParam("objectKey", objectKey)
            .`when`()
            .get("/api/v1/storage/presigned-download")
            .then()
            .statusCode(200)
            .body("objectKey", equalTo(objectKey))
            .body("downloadUrl", notNullValue())
    }
}
