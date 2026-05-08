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

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test class for {@link OwnerController}
 *
 * @author Colin But
 * @author Wick Dynex
 */
@WebMvcTest(OwnerController.class)
@DisabledInNativeImage
@DisabledInAotMode
class OwnerControllerTests {

	private static final int TEST_OWNER_ID = 1;

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private OwnerRepository owners;

	private Owner george() {
		Owner george = new Owner();
		george.setId(TEST_OWNER_ID);
		george.setFirstName("George");
		george.setLastName("Franklin");
		george.setAddress("110 W. Liberty St.");
		george.setCity("Madison");
		george.setTelephone("6085551023");
		Pet max = new Pet();
		PetType dog = new PetType();
		dog.setName("dog");
		max.setType(dog);
		max.setName("Max");
		max.setBirthDate(LocalDate.now());
		george.addPet(max);
		max.setId(1);
		return george;
	}

	@BeforeEach
	void setup() {
		Owner george = george();
		given(this.owners.findByLastNameStartingWith(eq("Franklin"), any(Pageable.class)))
			.willReturn(new PageImpl<>(List.of(george)));

		given(this.owners.findById(TEST_OWNER_ID)).willReturn(Optional.of(george));
		Visit visit = new Visit();
		visit.setDate(LocalDate.now());
		george.getPet("Max").getVisits().add(visit);
	}

	@Test
	void listOwnersSuccess() throws Exception {
		Page<Owner> tasks = new PageImpl<>(List.of(george(), new Owner()));
		when(this.owners.findByLastNameStartingWith(anyString(), any(Pageable.class))).thenReturn(tasks);
		mockMvc.perform(get("/api/owners?page=1"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.owners", hasSize(2)))
			.andExpect(jsonPath("$.currentPage", is(1)));
	}

	@Test
	void listOwnersByLastName() throws Exception {
		Page<Owner> tasks = new PageImpl<>(List.of(george()));
		when(this.owners.findByLastNameStartingWith(eq("Franklin"), any(Pageable.class))).thenReturn(tasks);
		mockMvc.perform(get("/api/owners?page=1&lastName=Franklin"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.owners", hasSize(1)))
			.andExpect(jsonPath("$.owners[0].lastName", is("Franklin")));
	}

	@Test
	void listOwnersNoResults() throws Exception {
		Page<Owner> tasks = new PageImpl<>(List.of());
		when(this.owners.findByLastNameStartingWith(eq("Unknown"), any(Pageable.class))).thenReturn(tasks);
		mockMvc.perform(get("/api/owners?page=1&lastName=Unknown"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.owners", hasSize(0)))
			.andExpect(jsonPath("$.totalElements", is(0)));
	}

	@Test
	void getOwnerSuccess() throws Exception {
		mockMvc.perform(get("/api/owners/{ownerId}", TEST_OWNER_ID))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.lastName", is("Franklin")))
			.andExpect(jsonPath("$.firstName", is("George")))
			.andExpect(jsonPath("$.address", is("110 W. Liberty St.")))
			.andExpect(jsonPath("$.city", is("Madison")))
			.andExpect(jsonPath("$.telephone", is("6085551023")));
	}

	@Test
	void getOwnerNotFound() throws Exception {
		when(this.owners.findById(99)).thenReturn(Optional.empty());
		mockMvc.perform(get("/api/owners/{ownerId}", 99)).andExpect(status().isNotFound());
	}

	@Test
	void createOwnerSuccess() throws Exception {
		String json = "{\"firstName\":\"Joe\",\"lastName\":\"Bloggs\","
				+ "\"address\":\"123 Caramel Street\",\"city\":\"London\"," + "\"telephone\":\"1316761638\"}";

		mockMvc.perform(post("/api/owners").contentType(MediaType.APPLICATION_JSON).content(json))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.firstName", is("Joe")))
			.andExpect(jsonPath("$.lastName", is("Bloggs")));
	}

	@Test
	void createOwnerValidationError() throws Exception {
		String json = "{\"firstName\":\"Joe\",\"lastName\":\"Bloggs\",\"city\":\"London\"}";

		mockMvc.perform(post("/api/owners").contentType(MediaType.APPLICATION_JSON).content(json))
			.andExpect(status().isBadRequest());
	}

	@Test
	void updateOwnerSuccess() throws Exception {
		String json = "{\"firstName\":\"Joe\",\"lastName\":\"Bloggs\","
				+ "\"address\":\"123 Caramel Street\",\"city\":\"London\"," + "\"telephone\":\"1616291589\"}";

		mockMvc
			.perform(put("/api/owners/{ownerId}", TEST_OWNER_ID).contentType(MediaType.APPLICATION_JSON).content(json))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.firstName", is("Joe")))
			.andExpect(jsonPath("$.lastName", is("Bloggs")));
	}

	@Test
	void updateOwnerNotFound() throws Exception {
		String json = "{\"firstName\":\"Joe\",\"lastName\":\"Bloggs\","
				+ "\"address\":\"123 Caramel Street\",\"city\":\"London\"," + "\"telephone\":\"1616291589\"}";

		when(this.owners.findById(99)).thenReturn(Optional.empty());
		mockMvc.perform(put("/api/owners/{ownerId}", 99).contentType(MediaType.APPLICATION_JSON).content(json))
			.andExpect(status().isNotFound());
	}

	@Test
	void updateOwnerValidationError() throws Exception {
		String json = "{\"firstName\":\"Joe\",\"lastName\":\"Bloggs\"}";

		mockMvc
			.perform(put("/api/owners/{ownerId}", TEST_OWNER_ID).contentType(MediaType.APPLICATION_JSON).content(json))
			.andExpect(status().isBadRequest());
	}

}
