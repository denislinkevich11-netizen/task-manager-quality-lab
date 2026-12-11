package by.edu.example.taskmanager.web;

import by.edu.example.taskmanager.dto.ApiError;
import by.edu.example.taskmanager.dto.CreateTaskRequest;
import by.edu.example.taskmanager.dto.UpdateTaskPriorityRequest;
import by.edu.example.taskmanager.dto.UpdateTaskStatusRequest;
import by.edu.example.taskmanager.model.Task;
import by.edu.example.taskmanager.model.TaskPriority;
import by.edu.example.taskmanager.model.TaskStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Интеграционные тесты HTTP-контракта Task Manager. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TaskControllerIT {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void createAndReadTaskThroughHttp() {
        ResponseEntity<Task> createdResponse = restTemplate.postForEntity(
                "/api/tasks", new CreateTaskRequest("CI task", "Integration test"), Task.class);
        assertEquals(HttpStatus.CREATED, createdResponse.getStatusCode());
        Task created = createdResponse.getBody();
        assertNotNull(created);
        assertEquals(TaskPriority.NORMAL, created.priority());
        assertNotNull(createdResponse.getHeaders().getFirst("X-Request-Id"));

        ResponseEntity<Task> readResponse = restTemplate.getForEntity(
                "/api/tasks/" + created.id(), Task.class);
        assertEquals(HttpStatus.OK, readResponse.getStatusCode());
        assertNotNull(readResponse.getBody());
        assertEquals(created.id(), readResponse.getBody().id());
    }

    @Test
    void invalidPriorityReturnsBadRequest() {
        ResponseEntity<ApiError> response = restTemplate.getForEntity(
                "/api/tasks?priority=URGENT", ApiError.class);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(400, response.getBody().status());
    }

    @Test
    void unknownTaskReturnsNotFound() {
        ResponseEntity<ApiError> response = restTemplate.getForEntity(
                "/api/tasks/987654321", ApiError.class);
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(404, response.getBody().status());
    }

    @Test
    void patchChangesStatusAndPriority() {
        Task created = restTemplate.postForObject(
                "/api/tasks", new CreateTaskRequest("Patch task", "", TaskPriority.LOW), Task.class);
        assertNotNull(created);

        ResponseEntity<Task> statusResponse = restTemplate.exchange(
                "/api/tasks/" + created.id() + "/status",
                HttpMethod.PATCH,
                new HttpEntity<>(new UpdateTaskStatusRequest(TaskStatus.IN_PROGRESS)),
                Task.class);
        assertEquals(HttpStatus.OK, statusResponse.getStatusCode());

        ResponseEntity<Task> priorityResponse = restTemplate.exchange(
                "/api/tasks/" + created.id() + "/priority",
                HttpMethod.PATCH,
                new HttpEntity<>(new UpdateTaskPriorityRequest(TaskPriority.HIGH)),
                Task.class);
        assertEquals(HttpStatus.OK, priorityResponse.getStatusCode());
        assertNotNull(priorityResponse.getBody());
        assertEquals(TaskPriority.HIGH, priorityResponse.getBody().priority());
        assertEquals(TaskStatus.IN_PROGRESS, priorityResponse.getBody().status());
    }

    @Test
    void priorityFilterReturnsOnlyRequestedPriority() {
        restTemplate.postForEntity(
                "/api/tasks", new CreateTaskRequest("Low filter", "", TaskPriority.LOW), Task.class);
        restTemplate.postForEntity(
                "/api/tasks", new CreateTaskRequest("High filter", "", TaskPriority.HIGH), Task.class);

        ResponseEntity<Task[]> response = restTemplate.getForEntity(
                "/api/tasks?priority=HIGH", Task[].class);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().length >= 1);
        assertTrue(java.util.Arrays.stream(response.getBody())
                .allMatch(task -> task.priority() == TaskPriority.HIGH));
    }
}
