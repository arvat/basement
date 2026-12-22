package radio.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import radio.model.storage.audio.Album;

@Repository
public interface AlbumRepository extends JpaRepository<Album, Long> {
	Album findFirstByTitle(String title);
	Album findFirstById(long id);
	Page<Album> findAllByOrderByIdDesc(Pageable pageable);
	Page<Album> findByGenresIdOrderByTitleAscReleaseYearAsc(Long genreId, Pageable pageable);
	Page<Album> findDistinctByTitleContainingIgnoreCaseOrArtistNameContainingIgnoreCaseOrderByTitleAscReleaseYearAsc(Pageable pageable, String title, String name);
	Long countByGenresId(Long genreId);
}