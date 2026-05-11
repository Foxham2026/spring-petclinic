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

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

/**
 * @author Juergen Hoeller
 * @author Ken Krebs
 * @author Arjen Poutsma
 * @author Michael Isvy
 * @author Wick Dynex
 */
@RestController
@RequestMapping("/api/owners")
class OwnerController {

	private final OwnerRepository owners;

	public OwnerController(OwnerRepository owners) {
		this.owners = owners;
	}

	@GetMapping
	public ResponseEntity<OwnerListResponse> listOwners(@RequestParam(defaultValue = "1") int page,
			@RequestParam(required = false) String lastName) {
		String searchName = (lastName != null) ? lastName : "";
		Page<Owner> ownersPage = findPaginatedForOwnersLastName(page, searchName);
		List<Owner> ownerList = ownersPage.getContent();
		OwnerListResponse response = new OwnerListResponse(ownerList, page, ownersPage.getTotalPages(),
				ownersPage.getTotalElements());
		return ResponseEntity.ok(response);
	}

	@GetMapping("/{ownerId}")
	public ResponseEntity<Owner> getOwner(@PathVariable("ownerId") int ownerId) {
		return this.owners.findById(ownerId).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
	}

	@PostMapping
	public ResponseEntity<Owner> createOwner(@Valid @RequestBody Owner owner) {
		this.owners.save(owner);
		return ResponseEntity.status(HttpStatus.CREATED).body(owner);
	}

	@PutMapping("/{ownerId}")
	public ResponseEntity<Owner> updateOwner(@PathVariable("ownerId") int ownerId, @Valid @RequestBody Owner owner) {
		return this.owners.findById(ownerId).map(existingOwner -> {
			owner.setId(ownerId);
			this.owners.save(owner);
			return ResponseEntity.ok(owner);
		}).orElse(ResponseEntity.notFound().build());
	}

	private Page<Owner> findPaginatedForOwnersLastName(int page, String lastname) {
		int pageSize = 5;
		Pageable pageable = PageRequest.of(page - 1, pageSize);
		return owners.findByLastNameStartingWith(lastname, pageable);
	}

	record OwnerListResponse(List<Owner> owners, int currentPage, int totalPages, long totalElements) {
	}

}
