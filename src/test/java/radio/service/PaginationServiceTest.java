package radio.service;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

import static org.assertj.core.api.Assertions.assertThat;

class PaginationServiceTest {

	private final PaginationService paginationService = new PaginationService();

	@Test
	void getDefaultPage_returnsOneWhenPageIsNull() {
		assertThat(paginationService.getDefaultPage(null)).isEqualTo(1);
	}

	@Test
	void getDefaultPage_returnsGivenPageWhenNotNull() {
		assertThat(paginationService.getDefaultPage(5)).isEqualTo(5);
	}

	@Test
	void getPageRequest_defaultsToFirstPageWithThirtySixItems() {
		PageRequest pageRequest = paginationService.getPageRequest(null);

		assertThat(pageRequest.getPageNumber()).isEqualTo(0);
		assertThat(pageRequest.getPageSize()).isEqualTo(36);
	}

	@Test
	void getPageRequest_convertsOneBasedPageToZeroBasedPageNumber() {
		PageRequest pageRequest = paginationService.getPageRequest(3);

		assertThat(pageRequest.getPageNumber()).isEqualTo(2);
		assertThat(pageRequest.getPageSize()).isEqualTo(36);
	}
}
