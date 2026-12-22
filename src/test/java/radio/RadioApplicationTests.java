package radio;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import radio.service.LocaleService;
import radio.service.PaginationService;
import radio.service.ResourceService;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({ "dev" })
class RadioApplicationTests {
	
	@Autowired
	private LocaleService localeService;
	
	@Autowired
	private ResourceService resourceService;
	
	@Autowired
	private PaginationService paginationService;
	
	@Test
	void paginationServiceTest() {
		assertThat(paginationService.getDefaultPage(null)).isEqualTo(1);
	}
	
	@Test
	void localeServiceTest() throws Exception {
		assertThat(localeService).isNotNull();
		assertThat(localeService.getLocale("dashboard.description")).isNotNull();
	}
	
	@Test
	void resourceServiceTest() throws Exception {
		assertThat(resourceService).isNotNull();

	}
}
