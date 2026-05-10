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
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledInNativeImage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.aot.DisabledInAotMode;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test class for {@link OwnerRestController}.
 */
@WebMvcTest(OwnerRestController.class)
@DisabledInNativeImage
@DisabledInAotMode
class OwnerRestControllerTests {

	private static final int TEST_OWNER_ID = 1;

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private OwnerRepository owners;

	private Owner george;

	@BeforeEach
	void setup() {
		this.george = buildOwner(TEST_OWNER_ID, "George", "Franklin", "110 W. Liberty St.", "Madison", "6085551023");
		given(this.owners.findById(TEST_OWNER_ID)).willReturn(Optional.of(this.george));
		given(this.owners.findByLastNameStartingWith(eq("Franklin"), any(Pageable.class)))
			.willReturn(new PageImpl<>(List.of(this.george)));
		given(this.owners.findByLastNameStartingWith(eq(""), any(Pageable.class)))
			.willReturn(new PageImpl<>(List.of(this.george)));
		given(this.owners.save(any(Owner.class))).willAnswer(invocation -> {
			Owner argument = invocation.getArgument(0);
			if (argument.getId() == null) {
				argument.setId(42);
			}
			return argument;
		});
	}

	@Test
	void listReturnsPageOfOwners() throws Exception {
		this.mockMvc.perform(get("/api/owners").param("lastName", "Franklin"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.items", org.hamcrest.Matchers.hasSize(1)))
			.andExpect(jsonPath("$.items[0].id").value(TEST_OWNER_ID))
			.andExpect(jsonPath("$.items[0].firstName").value("George"))
			.andExpect(jsonPath("$.items[0].lastName").value("Franklin"))
			.andExpect(jsonPath("$.currentPage").value(1));
	}

	@Test
	void listAllOwnersWhenNoLastName() throws Exception {
		this.mockMvc.perform(get("/api/owners"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.items", org.hamcrest.Matchers.hasSize(1)));
	}

	@Test
	void getOwnerReturnsOwnerWhenFound() throws Exception {
		this.mockMvc.perform(get("/api/owners/{id}", TEST_OWNER_ID))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(TEST_OWNER_ID))
			.andExpect(jsonPath("$.firstName").value("George"))
			.andExpect(jsonPath("$.lastName").value("Franklin"))
			.andExpect(jsonPath("$.address").value("110 W. Liberty St."))
			.andExpect(jsonPath("$.city").value("Madison"))
			.andExpect(jsonPath("$.telephone").value("6085551023"));
	}

	@Test
	void getOwnerReturns404WhenMissing() throws Exception {
		given(this.owners.findById(999)).willReturn(Optional.empty());
		this.mockMvc.perform(get("/api/owners/{id}", 999))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.status").value(404))
			.andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("999")));
	}

	@Test
	void createOwnerReturns201AndLocation() throws Exception {
		String body = ownerJson("Joe", "Bloggs", "123 Caramel Street", "London", "1316761638");

		this.mockMvc.perform(post("/api/owners").contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isCreated())
			.andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/api/owners/42")))
			.andExpect(jsonPath("$.id").value(42))
			.andExpect(jsonPath("$.firstName").value("Joe"));
	}

	@Test
	void createOwnerReturns400OnValidationFailure() throws Exception {
		String body = ownerJson("Joe", "Bloggs", "", "London", "abc");

		this.mockMvc.perform(post("/api/owners").contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.status").value(400))
			.andExpect(jsonPath("$.fieldErrors.address").exists())
			.andExpect(jsonPath("$.fieldErrors.telephone").exists());
		verify(this.owners, never()).save(any(Owner.class));
	}

	@Test
	void updateOwnerReturns200WithUpdatedValues() throws Exception {
		String body = ownerJson("George", "Franklin", "111 New Street", "Verona", "9995551111");

		this.mockMvc
			.perform(put("/api/owners/{id}", TEST_OWNER_ID).contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(TEST_OWNER_ID))
			.andExpect(jsonPath("$.address").value("111 New Street"))
			.andExpect(jsonPath("$.city").value("Verona"))
			.andExpect(jsonPath("$.telephone").value("9995551111"));
	}

	@Test
	void updateOwnerReturns404WhenMissing() throws Exception {
		given(this.owners.findById(999)).willReturn(Optional.empty());
		String body = ownerJson("George", "Franklin", "111 New Street", "Verona", "9995551111");

		this.mockMvc.perform(put("/api/owners/{id}", 999).contentType(MediaType.APPLICATION_JSON).content(body))
			.andExpect(status().isNotFound());
	}

	@Test
	void deleteOwnerReturns204WhenFound() throws Exception {
		this.mockMvc.perform(delete("/api/owners/{id}", TEST_OWNER_ID)).andExpect(status().isNoContent());
		verify(this.owners).delete(this.george);
	}

	@Test
	void deleteOwnerReturns404WhenMissing() throws Exception {
		given(this.owners.findById(999)).willReturn(Optional.empty());
		this.mockMvc.perform(delete("/api/owners/{id}", 999)).andExpect(status().isNotFound());
		verify(this.owners, never()).delete(any(Owner.class));
	}

	private static String ownerJson(String firstName, String lastName, String address, String city, String telephone) {
		return String.format(
				"{\"firstName\":\"%s\",\"lastName\":\"%s\",\"address\":\"%s\",\"city\":\"%s\",\"telephone\":\"%s\"}",
				firstName, lastName, address, city, telephone);
	}

	private static Owner buildOwner(int id, String firstName, String lastName, String address, String city,
			String telephone) {
		Owner owner = new Owner();
		owner.setId(id);
		owner.setFirstName(firstName);
		owner.setLastName(lastName);
		owner.setAddress(address);
		owner.setCity(city);
		owner.setTelephone(telephone);
		return owner;
	}

}
