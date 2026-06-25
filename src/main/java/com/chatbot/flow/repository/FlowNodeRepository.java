package com.chatbot.flow.repository;

import com.chatbot.flow.domain.entity.FlowNode;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FlowNodeRepository extends JpaRepository<FlowNode, Long> {

    List<FlowNode> findByFlowId(Long flowId);

    List<FlowNode> findByFlowIdAndCode(Long flowId, String code);
}
