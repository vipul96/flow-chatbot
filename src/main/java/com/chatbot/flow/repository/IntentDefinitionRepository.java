package com.chatbot.flow.repository;

import com.chatbot.flow.domain.entity.IntentDefinition;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IntentDefinitionRepository extends JpaRepository<IntentDefinition, Long> {

    List<IntentDefinition> findByActiveTrueOrderByPriorityDesc();
}
