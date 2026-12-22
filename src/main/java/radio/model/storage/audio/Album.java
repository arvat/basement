package radio.model.storage.audio;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Data;
import radio.model.storage.Resource;

@Entity
@Table(name="album")
@Data
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"}) 
public class Album {

	@Id
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "album_sequence")
	@SequenceGenerator(name = "album_sequence", sequenceName = "album_sequence", allocationSize = 1)
    private long id;
	
	private String title;
	
	private Integer releaseYear;
	
	@ManyToMany(fetch=FetchType.LAZY, cascade=CascadeType.MERGE)
	@JoinTable(name="album_genre",
			joinColumns=@JoinColumn(name="albumId"),
			inverseJoinColumns=@JoinColumn(name="genreId"))
	@JsonIgnore
	private Set<Genre> genres = new HashSet<>();
	
	private Integer bitrate;
	
	@ManyToOne(fetch=FetchType.LAZY, cascade=CascadeType.REMOVE)
    @JoinColumn(name="coverResourceId")
    private Resource coverResource;
	
    @OneToMany(fetch=FetchType.LAZY, orphanRemoval=true, mappedBy="album")
    @OrderBy("disc ASC, number ASC")
 	@JsonIgnore
    private List<Track> tracks;
    
    private String artistName;
    
    private String uploadedBy;
}