package com.krishu.caretracev2.Controller;

import com.krishu.caretracev2.DTO.MemoryRequest;
import com.krishu.caretracev2.DTO.MemoryResponse;
import com.krishu.caretracev2.Service.MemoryService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/memory")
public class MemoryController {
    private final MemoryService memoryService;

    public MemoryController(MemoryService memoryService) {
        this.memoryService = memoryService;
    }

    @PostMapping("/addMemory/{patientId}")
    public ResponseEntity<MemoryResponse> addMemory(
            @PathVariable String patientId,
            @RequestPart("request") @Valid MemoryRequest request,
            @RequestPart(value = "photoFile", required = false) MultipartFile photoFile,
            Authentication authentication) {
        return ResponseEntity.ok(memoryService.addMemory(patientId, request, photoFile, authentication));
    }

    @PostMapping("/addMyMemory")
    public ResponseEntity<MemoryResponse> addMyMemory(
            @RequestPart("request") @Valid MemoryRequest request,
            @RequestPart(value = "photoFile", required = false) MultipartFile photoFile,
            Authentication authentication) {
        return ResponseEntity.ok(memoryService.addMyMemory(request, photoFile, authentication));
    }

    @GetMapping("/getMemories/{patientId}")
    public ResponseEntity<List<MemoryResponse>> getMemories(
            @PathVariable String patientId,
            Authentication authentication) {
        return ResponseEntity.ok(memoryService.getMemories(patientId, authentication));
    }

    @GetMapping("/getMyMemories")
    public ResponseEntity<List<MemoryResponse>> getMyMemories(
            Authentication authentication) {
        return ResponseEntity.ok(memoryService.getMyMemories(authentication));
    }

    @GetMapping("/getMemory/{patientId}/{memoryId}")
    public ResponseEntity<MemoryResponse> getMemory(
            @PathVariable String patientId,
            @PathVariable String memoryId,
            Authentication authentication) {
        return ResponseEntity.ok(memoryService.getMemory(patientId, memoryId, authentication));
    }

    @GetMapping("/getMyMemory/{memoryId}")
    public ResponseEntity<MemoryResponse> getMyMemory(
            @PathVariable String memoryId,
            Authentication authentication) {
        return ResponseEntity.ok(memoryService.getMyMemory(memoryId, authentication));
    }

    @PutMapping("/updateMemory/{patientId}/{memoryId}")
    public ResponseEntity<MemoryResponse> updateMemory(
            @PathVariable String patientId,
            @PathVariable String memoryId,
            @RequestPart("request") @Valid MemoryRequest request,
            @RequestPart(value = "photoFile", required = false) MultipartFile photoFile,
            Authentication authentication) {
        return ResponseEntity.ok(memoryService.updateMemory(patientId, memoryId, request, photoFile, authentication));
    }

    @PutMapping("/updateMyMemory/{memoryId}")
    public ResponseEntity<MemoryResponse> updateMyMemory(
            @PathVariable String memoryId,
            @RequestPart("request") @Valid MemoryRequest request,
            @RequestPart(value = "photoFile", required = false) MultipartFile photoFile,
            Authentication authentication) {
        return ResponseEntity.ok(memoryService.updateMyMemory(memoryId, request, photoFile, authentication));
    }

    @DeleteMapping("/archiveMemory/{patientId}/{memoryId}")
    public ResponseEntity<Void> archiveMemory(
            @PathVariable String patientId,
            @PathVariable String memoryId,
            Authentication authentication) {
        memoryService.archiveMemory(patientId, memoryId, authentication);
        return ResponseEntity.noContent().build();
    }
}
