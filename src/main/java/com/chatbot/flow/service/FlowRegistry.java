package com.chatbot.flow.service;

import com.chatbot.flow.domain.entity.FlowDefinition;
import com.chatbot.flow.domain.entity.FlowNode;
import com.chatbot.flow.domain.entity.FlowTransition;
import com.chatbot.flow.domain.enums.TriggerType;
import com.chatbot.flow.repository.FlowDefinitionRepository;
import com.chatbot.flow.repository.FlowNodeRepository;
import com.chatbot.flow.repository.FlowTransitionRepository;
import jakarta.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class FlowRegistry {

    private final FlowDefinitionRepository flowDefinitionRepository;
    private final FlowNodeRepository flowNodeRepository;
    private final FlowTransitionRepository flowTransitionRepository;

    private final Map<String, FlowDefinition> flowsByCode = new HashMap<>();
    private final Map<Long, Map<String, FlowNode>> nodesByFlow = new HashMap<>();
    private final Map<Long, Map<String, List<FlowTransition>>> transitionsByFlow = new HashMap<>();

    public FlowRegistry(
            FlowDefinitionRepository flowDefinitionRepository,
            FlowNodeRepository flowNodeRepository,
            FlowTransitionRepository flowTransitionRepository) {
        this.flowDefinitionRepository = flowDefinitionRepository;
        this.flowNodeRepository = flowNodeRepository;
        this.flowTransitionRepository = flowTransitionRepository;
    }

    @PostConstruct
    public void loadFlows() {
        flowsByCode.clear();
        nodesByFlow.clear();
        transitionsByFlow.clear();

        for (FlowDefinition flow : flowDefinitionRepository.findAll()) {
            if (!Boolean.TRUE.equals(flow.getActive())) {
                continue;
            }
            flowsByCode.put(flow.getCode(), flow);

            Map<String, FlowNode> nodeMap = flowNodeRepository.findByFlowId(flow.getId()).stream()
                    .collect(Collectors.toMap(FlowNode::getCode, node -> node));
            nodesByFlow.put(flow.getId(), nodeMap);

            Map<String, List<FlowTransition>> transitionMap = flowTransitionRepository.findByFlowId(flow.getId()).stream()
                    .collect(Collectors.groupingBy(FlowTransition::getFromNodeCode));
            transitionsByFlow.put(flow.getId(), transitionMap);
        }
    }

    public FlowDefinition getFlow(String flowCode) {
        FlowDefinition flow = flowsByCode.get(flowCode);
        if (flow == null) {
            throw new IllegalArgumentException("Unknown flow: " + flowCode);
        }
        return flow;
    }

    public FlowNode getNode(String flowCode, String nodeCode) {
        FlowDefinition flow = getFlow(flowCode);
        FlowNode node = nodesByFlow.get(flow.getId()).get(nodeCode);
        if (node == null) {
            throw new IllegalStateException("Node not found: " + flowCode + "/" + nodeCode);
        }
        return node;
    }

    public List<FlowTransition> getTransitions(String flowCode, String fromNodeCode) {
        FlowDefinition flow = getFlow(flowCode);
        return transitionsByFlow.getOrDefault(flow.getId(), Map.of())
                .getOrDefault(fromNodeCode, List.of());
    }

    public Optional<FlowTransition> findTransition(
            String flowCode, String fromNodeCode, TriggerType triggerType, String triggerValue) {
        return getTransitions(flowCode, fromNodeCode).stream()
                .filter(t -> t.getTriggerType() == triggerType)
                .filter(t -> triggerValue == null || triggerValue.equalsIgnoreCase(t.getTriggerValue()))
                .findFirst();
    }
}
