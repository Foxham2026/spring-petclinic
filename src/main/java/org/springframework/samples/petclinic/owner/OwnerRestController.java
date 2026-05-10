/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.owner;

import java.net.URI;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import jakarta.validation.Valid;

/**
 * RESTful controller exposing CRUD operations on {@link Owner} resources. Lives alongside
 * the existing Thymeleaf {@link OwnerController} so the web UI keeps working while
 * clients can opt in to the JSON API under <code>/api/owners</code>.
 */
@RestController
@RequestMapping("/api/owners")
class OwnerRestController {

	private static final int DEFAULT_PAGE_SIZE = 5;

	private final OwnerRepository owners;

	OwnerRestController(OwnerRepository owners) {
		this.owners = owners;
	}

	@GetMapping
	public Map<String, Object> listOwners(@RequestParam(name = "lastName", required = false) String lastName,
			@RequestParam(name = "page", defaultValue = "1") int page,
			@RequestParam(name = "size", defaultValue = "" + DEFAULT_PAGE_SIZE) int size) {
		int pageIndex = Math.max(page, 1) - 1;
		Pageable pageable = PageRequest.of(pageIndex, size);
		String search = (lastName != null) ? lastName : "";
		Page<Owner> result = this.owners.findByLastNameStartingWith(search, pageable);

		List<OwnerDto> items = result.getContent().stream().map(OwnerDto::fromEntity).toList();
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("items", items);
		body.put("currentPage", result.getNumber() + 1);
		body.put("totalPages", result.getTotalPages());
		body.put("totalItems", result.getTotalElements());
		body.put("pageSize", result.getSize());
		return body;
	}

	@GetMapping("/{ownerId}")
	public OwnerDto getOwner(@PathVariable("ownerId") int ownerId) {
		Owner owner = this.owners.findById(ownerId).orElseThrow(() -> new OwnerNotFoundException(ownerId));
		return OwnerDto.fromEntity(owner);
	}

	@PostMapping
	public ResponseEntity<OwnerDto> createOwner(@Valid @RequestBody OwnerDto request) {
		Owner owner = new Owner();
		request.applyTo(owner);
		Owner saved = this.owners.save(owner);

		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
			.path("/{id}")
			.buildAndExpand(saved.getId())
			.toUri();
		return ResponseEntity.created(location).body(OwnerDto.fromEntity(saved));
	}

	@PutMapping("/{ownerId}")
	public OwnerDto updateOwner(@PathVariable("ownerId") int ownerId, @Valid @RequestBody OwnerDto request) {
		Optional<Owner> existing = this.owners.findById(ownerId);
		Owner owner = existing.orElseThrow(() -> new OwnerNotFoundException(ownerId));
		request.applyTo(owner);
		Owner saved = this.owners.save(owner);
		return OwnerDto.fromEntity(saved);
	}

	@DeleteMapping("/{ownerId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteOwner(@PathVariable("ownerId") int ownerId) {
		Owner owner = this.owners.findById(ownerId).orElseThrow(() -> new OwnerNotFoundException(ownerId));
		this.owners.delete(owner);
	}

	@ExceptionHandler(OwnerNotFoundException.class)
	ResponseEntity<Map<String, Object>> handleNotFound(OwnerNotFoundException ex) {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("status", HttpStatus.NOT_FOUND.value());
		body.put("error", "Not Found");
		body.put("message", ex.getMessage());
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
		Map<String, String> fieldErrors = new HashMap<>();
		for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
			fieldErrors.putIfAbsent(fieldError.getField(),
					(fieldError.getDefaultMessage() != null) ? fieldError.getDefaultMessage() : "invalid");
		}
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("status", HttpStatus.BAD_REQUEST.value());
		body.put("error", "Bad Request");
		body.put("message", "Validation failed");
		body.put("fieldErrors", fieldErrors);
		return ResponseEntity.badRequest().body(body);
	}

	static class OwnerNotFoundException extends RuntimeException {

		OwnerNotFoundException(int ownerId) {
			super("Owner not found with id: " + ownerId);
		}

	}

}
