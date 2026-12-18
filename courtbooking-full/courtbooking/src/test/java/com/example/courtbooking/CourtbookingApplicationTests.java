package com.example.courtbooking;

import com.example.courtbooking.model.User;
import com.example.courtbooking.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class CourtbookingApplicationTests {

	@Autowired
	private WebApplicationContext wac;

	@Autowired
	private UserRepository userRepository;

	@Test
	void contextLoads() {
	}

	@Test
	void adminLogoutInvalidatesSessionAndBlocksCachedBackNavigation() throws Exception {
		User admin = new User();
		admin.setName("Test Admin");
		admin.setEmail("logout-test-admin@example.com");
		admin.setPhone("01012345678");
		admin.setPassword(new BCryptPasswordEncoder().encode("secret123"));
		admin.setRole("ADMIN");
		userRepository.save(admin);

		MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();

		MvcResult loginResult = mockMvc.perform(post("/login")
						.param("email", "logout-test-admin@example.com")
						.param("password", "secret123"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/home"))
				.andReturn();

		MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);

		mockMvc.perform(get("/admin/home").session(session))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", containsString("no-store")))
				.andExpect(header().string("Cache-Control", containsString("no-cache")))
				.andExpect(header().string("Pragma", "no-cache"))
				.andExpect(header().string("Expires", "Thu, 01 Jan 1970 00:00:00 GMT"));

		mockMvc.perform(post("/logout").session(session))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login?logout"));

		assertTrue(session.isInvalid());

		mockMvc.perform(get("/admin/home"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/login"));
	}

}
