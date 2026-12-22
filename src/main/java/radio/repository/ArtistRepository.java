package radio.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import radio.model.storage.audio.Artist;

@Repository
public interface ArtistRepository extends JpaRepository<Artist, Long> {
	Page<Artist> findAllByOrderByIdDesc(Pageable pageable);
	Page<Artist> findByNameContainingIgnoreCase(Pageable pageable, String name);
	Artist findFirstByName(String name);
}