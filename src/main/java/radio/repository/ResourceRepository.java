package radio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import radio.model.storage.Resource;

@Repository
public interface ResourceRepository extends JpaRepository<Resource, Long> {
	Resource findFirstByFilename(String filename);
}