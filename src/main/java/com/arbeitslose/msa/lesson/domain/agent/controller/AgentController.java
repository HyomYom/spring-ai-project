package com.arbeitslose.msa.lesson.domain.agent.controller;


import com.arbeitslose.msa.lesson.domain.agent.service.AgentService;
import com.arbeitslose.msa.lesson.global.response.ApiResponse;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/agent")
public class AgentController {

  private final AgentService agentService;

  /**
   * 1. 기본 ReAct Agent 실행 (자율적 문제 해결) 상황에 따라 필요한 도구를 스스로 선택해 결과를 도출합니다.
   */
  @PostMapping("/solve")
  public ApiResponse<Map<String, Object>> solve(@RequestBody Map<String, String> request) {
    String goal = request.get("goal");
    log.info("API 호출 - ReAct Agent : {}", goal);

    String result = agentService.solveWithAgent(goal);

    return ApiResponse.ok(Map.of(
        "mode", "ReAct",
        "goal", goal,
        "result", result
    ));
  }

  /**
   * 2. 제한된 도구만 사용하는 Agent 특정 목적(예: 계산 전용)을 위해 허용된 도구 리스트만 주입합니다.
   */
  @PostMapping("/solve/limited")
  public ApiResponse<Map<String, Object>> solveWithLimitedTools(
      @RequestBody Map<String, Object> request) {
    String goal = (String) request.get("goal");
    @SuppressWarnings("unchecked")
    List<String> toolNames = (List<String>) request.get("tools");

    log.info("API 호출 - Limited Tools: {}, Tools: {}", goal, toolNames);

    String result = agentService.solveWithLimitedTools(goal, toolNames.toArray(new String[0]));

    return ApiResponse.ok(Map.of(
        "goal", goal,
        "usedTools", toolNames,
        "result", result
    ));
  }

  /**
   * 3. 계획-실행(Plan-and-Execute) Agent 작업을 바로 실행하지 않고 전체 로드맵을 먼저 설계한 뒤 수행합니다.
   */
  @PostMapping("/plan-execute")
  public ApiResponse<Map<String, Object>> planAndExecute(@RequestBody Map<String, String> request) {
    String goal = request.get("goal");
    log.info("API 호출 - Plan & Execute: {}", goal);

    String result = agentService.planAndExecute(goal);

    return ApiResponse.ok(Map.of(
        "mode", "Plan-and-Execute",
        "goal", goal,
        "result", result
    ));
  }

  /**
   * 4. 자기 반성(Self-Reflection) Agent 답변을 생성한 후 스스로 검토하고 수정하는 과정을 거칩니다.
   */
  @PostMapping("/reflect")
  public ApiResponse<Map<String, Object>> solveWithReflection(
      @RequestBody Map<String, Object> request) {
    String problem = (String) request.get("problem");
    int maxIterations =
        request.get("maxIterations") != null ? (int) request.get("maxIterations") : 3;

    log.info("API 호출 - Reflection: {}, Max: {}", problem, maxIterations);

    String result = agentService.solveWithReflection(problem, maxIterations);

    return ApiResponse.ok(Map.of(
        "mode", "Self-Reflection",
        "problem", problem,
        "iterations", maxIterations,
        "result", result
    ));
  }


}
