package radio.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.support.ResourceRegion;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRange;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

import radio.repository.ResourceRepository;

@Controller
public class ResourceController {

	@Autowired
	private ResourceRepository resourceRepository;

	@GetMapping(value = "/resource/{id}.{ext}")
	public ResponseEntity<ResourceRegion> getResource(
			@RequestHeader HttpHeaders headers,
			@PathVariable("id") long id,
			@PathVariable("ext") String ext) throws IOException {
		radio.model.storage.Resource resource = resourceRepository.findById(id).orElse(null);
		if (resource == null) {
			return ResponseEntity.notFound().build();
		}

		FileSystemResource fileResource = new FileSystemResource(resource.getPath());
		List<HttpRange> ranges = headers.getRange();
		ResourceRegion region = ranges.isEmpty()
				? new ResourceRegion(fileResource, 0, fileResource.contentLength())
				: ranges.get(0).toResourceRegion(fileResource);

		ResponseEntity.BodyBuilder builder = ranges.isEmpty()
				? ResponseEntity.ok()
				: ResponseEntity.status(HttpStatus.PARTIAL_CONTENT);

		builder.contentType(resolveMediaType(ext))
				.header("Content-Disposition", "filename=" + id + "." + ext)
				.header("Accept-Ranges", "bytes");
		if (ext.equals("jpg")) {
			builder.header("Cache-Control", "max-age=31536000");
		}

		return builder.body(region);
	}

	private MediaType resolveMediaType(String ext) {
		if (ext.equals("mp3")) {
			return MediaType.parseMediaType("audio/mpeg");
		}
		if (ext.equals("m4a")) {
			return MediaType.parseMediaType("audio/mp4");
		}
		if (ext.equals("jpg")) {
			return MediaType.IMAGE_JPEG;
		}
		return MediaType.APPLICATION_OCTET_STREAM;
	}
}
