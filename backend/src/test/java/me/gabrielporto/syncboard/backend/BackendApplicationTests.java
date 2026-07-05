package me.gabrielporto.syncboard.backend;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BackendApplicationTests {

	@Test
	void shouldExposeApplicationClass() {
		assertThat(BackendApplication.class).isNotNull();
	}

}
