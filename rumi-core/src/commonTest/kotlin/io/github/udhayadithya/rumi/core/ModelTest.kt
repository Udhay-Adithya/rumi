package io.github.udhayadithya.rumi.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ModelTest {
    @Test
    fun messageTextContentJoinsTextPartsOnly() {
        val message =
            ChatMessage(
                id = "m1",
                role = MessageRole.Assistant,
                parts =
                    listOf(
                        MessagePart.Text("first"),
                        MessagePart.ToolCall(id = "t1", name = "search"),
                        MessagePart.Text("second"),
                    ),
            )

        assertEquals("first\nsecond", message.textContent)
    }

    @Test
    fun approvalIsResolvedOnlyWithADecision() {
        val pending = ApprovalRequest(id = "a1", title = "Run migration")
        val approved = pending.copy(decision = ApprovalDecision.Approve)

        assertFalse(pending.isResolved)
        assertTrue(approved.isResolved)
    }

    @Test
    fun sourceDomainFallsBackToUrlHost() {
        val withDomain =
            Source(id = "s1", title = "Docs", url = "https://example.com/path", domain = "docs.example.com")
        val withoutDomain = Source(id = "s2", title = "Spec", url = "https://spec.example.org:8443/v1?q=1")
        val bare = Source(id = "s3", title = "Local", url = "guide/intro")

        assertEquals("docs.example.com", withDomain.resolvedDomain())
        assertEquals("spec.example.org:8443", withoutDomain.resolvedDomain())
        assertEquals("guide", bare.resolvedDomain())
    }

    @Test
    fun messagePartsWrapNormalizedSourcesAndArtifacts() {
        val source = Source(id = "s1", title = "Docs", url = "https://example.com")
        val artifact = Artifact(id = "a1", title = "Brief")
        val sourcePart: MessagePart = MessagePart.Source(source, citationIndex = 1)
        val artifactPart: MessagePart = MessagePart.Artifact(artifact)

        assertEquals(source, (sourcePart as MessagePart.Source).source)
        assertEquals(artifact, (artifactPart as MessagePart.Artifact).artifact)
    }

    @Test
    fun modelsStoreCapabilitiesAndAttachments() {
        val model =
            ModelOption(
                id = "model-1",
                name = "Atlas",
                provider = "Example",
                contextWindowTokens = 128_000,
                capabilities = setOf(ModelCapability.Tools, ModelCapability.Reasoning),
            )
        val submission =
            PromptSubmission(
                text = "Summarize this",
                attachments = listOf(PromptAttachment(id = "f1", name = "brief.pdf", kind = AttachmentKind.Document)),
            )

        assertEquals(setOf(ModelCapability.Tools, ModelCapability.Reasoning), model.capabilities)
        assertEquals("brief.pdf", submission.attachments.single().name)
    }
}
