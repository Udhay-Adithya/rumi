package io.github.udhayadithya.rumi.sample

import io.github.udhayadithya.rumi.core.ActivityStatus
import io.github.udhayadithya.rumi.core.ModelCapability
import io.github.udhayadithya.rumi.core.ModelOption
import io.github.udhayadithya.rumi.core.PlanStep
import io.github.udhayadithya.rumi.core.PromptAttachment
import io.github.udhayadithya.rumi.core.PromptSuggestion
import io.github.udhayadithya.rumi.core.Source
import io.github.udhayadithya.rumi.core.TaskItem

internal const val SESSION_CONTEXT_CAPACITY = 32_000
internal const val INITIAL_SESSION_TOKENS = 22_400

internal val SampleModels =
    listOf(
        ModelOption(
            id = "atlas-pro",
            name = "Atlas Pro",
            provider = "Rumi Labs",
            description = "Balanced model for research, planning, and tool use.",
            contextWindowTokens = 128_000,
            capabilities = setOf(ModelCapability.Reasoning, ModelCapability.Tools, ModelCapability.Vision),
            badge = "Default",
        ),
        ModelOption(
            id = "atlas-mini",
            name = "Atlas Mini",
            provider = "Rumi Labs",
            description = "Low-latency model for quick drafts and short answers.",
            contextWindowTokens = 32_000,
            capabilities = setOf(ModelCapability.Tools, ModelCapability.Streaming),
            badge = "Fast",
        ),
        ModelOption(
            id = "local-8b",
            name = "Local 8B",
            provider = "On device",
            description = "Private model for offline notes and summaries.",
            contextWindowTokens = 8_000,
            capabilities = setOf(ModelCapability.Streaming),
            badge = "Private",
        ),
    )

internal val SampleSources =
    listOf(
        Source(
            id = "source-1",
            title = "Pilot-line tracker: 2026 update",
            url = "https://pilotwatch.example.org/2026/solid-state-map",
            snippet = "Tracks announced pilot lines, chemistry choices, and expected start dates across regions.",
            index = 1,
        ),
        Source(
            id = "source-2",
            title = "Electrolyte cost curve",
            url = "https://energybrief.example.net/notes/electrolyte-costs",
            snippet = "Compares sulfide and oxide electrolyte costs per kilogram and highlights scale assumptions.",
            index = 2,
        ),
        Source(
            id = "source-3",
            title = "Pack validation roundup",
            url = "https://packlab.example.com/reports/validation-2026",
            snippet = "Summarizes cycle-life and safety results published by independent test labs.",
            index = 3,
        ),
    )

internal val SampleSuggestions =
    listOf(
        PromptSuggestion(
            id = "suggest-plan",
            label = "Draft a research plan",
            prompt = "Draft a focused research plan for solid-state battery manufacturing.",
            description = "Break the question into three working days.",
        ),
        PromptSuggestion(
            id = "suggest-compare",
            label = "Compare two approaches",
            prompt = "Compare sulfide and oxide solid electrolytes for automotive packs.",
        ),
        PromptSuggestion(
            id = "suggest-risk",
            label = "List open risks",
            prompt = "List the main technical and supply risks for solid-state battery scale-up.",
        ),
    )

internal val SampleAttachments =
    listOf(
        PromptAttachment(id = "attachment-notes", name = "research-notes.md", sizeLabel = "12 KB"),
        PromptAttachment(id = "attachment-pdf", name = "pilot-lines.pdf", sizeLabel = "2.4 MB"),
        PromptAttachment(id = "attachment-csv", name = "cost-model.csv", sizeLabel = "38 KB"),
    )

internal val SamplePlanSteps =
    listOf(
        PlanStep(
            id = "step-1",
            title = "Define the question",
            description = "Agree on scope and success criteria.",
            status = ActivityStatus.Completed,
        ),
        PlanStep(
            id = "step-2",
            title = "Gather sources",
            description = "Prefer primary sources and recent filings.",
            status = ActivityStatus.Completed,
        ),
        PlanStep(
            id = "step-3",
            title = "Synthesize findings",
            description = "Cluster evidence into themes.",
            status = ActivityStatus.InProgress,
        ),
        PlanStep(
            id = "step-4",
            title = "Draft the brief",
            description = "Lead with decisions, then evidence.",
            status = ActivityStatus.Pending,
        ),
    )

internal val SampleTasks =
    listOf(
        TaskItem(id = "task-1", title = "Fetch source metadata", status = ActivityStatus.Completed, meta = "3 sources"),
        TaskItem(
            id = "task-2",
            title = "Build comparison grid",
            status = ActivityStatus.InProgress,
            progress = 0.64f,
            meta = "64%",
        ),
        TaskItem(id = "task-3", title = "Summarize cost drivers", status = ActivityStatus.Pending, meta = "Queued"),
        TaskItem(
            id = "task-4",
            title = "Publish review brief",
            status = ActivityStatus.WaitingForInput,
            meta = "Needs approval",
        ),
    )
