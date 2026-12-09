package com.example.domain.usecase

import com.example.domain.model.AssistantMode

object AssistantStateMachine {

    private val allowedTransitions: Map<AssistantMode, Set<AssistantMode>> = mapOf(
        AssistantMode.IDLE to setOf(
            AssistantMode.IDLE,
            AssistantMode.LISTENING,
            AssistantMode.PROCESSING,
            AssistantMode.SPEAKING,
            AssistantMode.ERROR
        ),
        AssistantMode.LISTENING to setOf(
            AssistantMode.IDLE,
            AssistantMode.PROCESSING,
            AssistantMode.ERROR
        ),
        AssistantMode.PROCESSING to setOf(
            AssistantMode.IDLE,
            AssistantMode.SPEAKING,
            AssistantMode.ERROR
        ),
        AssistantMode.SPEAKING to setOf(
            AssistantMode.IDLE,
            AssistantMode.LISTENING,
            AssistantMode.PROCESSING,
            AssistantMode.ERROR
        ),
        AssistantMode.ERROR to setOf(
            AssistantMode.IDLE,
            AssistantMode.LISTENING,
            AssistantMode.PROCESSING
        )
    )

    fun canTransition(from: AssistantMode, to: AssistantMode): Boolean {
        return allowedTransitions[from]?.contains(to) == true
    }

    fun transition(from: AssistantMode, to: AssistantMode): AssistantMode {
        return if (canTransition(from, to)) to else from
    }
}
