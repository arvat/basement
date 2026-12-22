package radio.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

@Service
public class PaginationService {

	private static final int ITEMS_PER_PAGE = 36;
	
	public PageRequest getPageRequest(Integer currentPage) {
		return PageRequest.of(getDefaultPage(currentPage) - 1, ITEMS_PER_PAGE);
	}
	
	public int getDefaultPage(Integer page) {
		if (page == null) {
			return 1;
		}
		
		return page;
	}
}
