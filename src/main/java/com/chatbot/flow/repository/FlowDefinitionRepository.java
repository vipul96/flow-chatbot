package com.chatbot.flow.repository;

import com.chatbot.flow.domain.entity.FlowDefinition;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FlowDefinitionRepository extends JpaRepository<FlowDefinition, Long> {

    Optional<FlowDefinition> findByCodeAndActiveTrue(String code);
}
