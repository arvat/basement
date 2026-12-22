package radio.model.storage;

import java.io.File;

import org.apache.commons.io.FileUtils;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PreRemove;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.Data;

@Entity
@Table(name = "resource")
@Data
public class Resource {

	@Id
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "resource_sequence")
	@SequenceGenerator(name = "resource_sequence", sequenceName = "resource_sequence", allocationSize = 1)
    private long id;
	
	private int type;
	
	@Column(length = 1024)
	private String path;
    
	@Column(length = 1024)
	private String filename;
	
    @PreRemove
    public void delete() {
		if (path != null) {
			FileUtils.deleteQuietly(new File(path));
		}
	}
}
