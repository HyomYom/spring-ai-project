package com.arbeitslose.msa.lesson.domain.user;


import com.arbeitslose.msa.lesson.domain.user.dto.request.UserRequest;
import com.arbeitslose.msa.lesson.domain.user.dto.response.UserResponse;
import com.arbeitslose.msa.lesson.domain.user.service.UserService;
import com.arbeitslose.msa.lesson.global.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

  private final UserService userService;

  @GetMapping("/{id}")
  public ApiResponse<UserResponse> getUserById(@PathVariable Long id) {
    return ApiResponse.ok(userService.getUserById(id));
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public void userCreate(@Valid @RequestBody UserRequest request) {
    ApiResponse.ok(userService.save(request));
    return;
  }

  @PutMapping
  public ApiResponse<UserResponse> update(@PathVariable Long id, @RequestBody UserRequest request) {
    return ApiResponse.ok(userService.update(id, request));
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable Long id) {
    userService.deleteById(id);
  }

}
