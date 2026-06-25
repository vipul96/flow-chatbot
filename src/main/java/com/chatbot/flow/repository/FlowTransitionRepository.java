package com.chatbot.flow.repository;

import com.chatbot.flow.domain.entity.FlowTransition;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FlowTransitionRepository extends JpaRepository<FlowTransition, Long> {

    List<FlowTransition> findByFlowId(Long flowId);
}
