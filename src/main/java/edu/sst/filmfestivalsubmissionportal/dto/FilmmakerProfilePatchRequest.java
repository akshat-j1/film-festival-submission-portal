package edu.sst.filmfestivalsubmissionportal.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import edu.sst.filmfestivalsubmissionportal.validation.ExplicitNullCheckable;
import edu.sst.filmfestivalsubmissionportal.validation.NoExplicitNulls;
import edu.sst.filmfestivalsubmissionportal.validation.TrimmedLength;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@NoExplicitNulls
public class FilmmakerProfilePatchRequest implements ExplicitNullCheckable {

    @TrimmedLength(min = 2, max = 100, message = "Name must be between 2 and 100 characters after trimming")
    private String name;
    private boolean namePresent;

    @Email(message = "Email must be valid")
    @TrimmedLength(min = 1, max = 254, message = "Email must be nonblank and at most 254 characters")
    private String email;
    private boolean emailPresent;

    @TrimmedLength(min = 5, max = 1000, message = "Bio must be between 5 and 1000 characters after trimming")
    private String bio;
    private boolean bioPresent;

    @Size(max = 10, message = "Tags must contain at most 10 items")
    private List<
            @NotBlank(message = "Tag must not be blank")
            @TrimmedLength(min = 1, max = 40, message = "Tag must be between 1 and 40 characters after trimming")
            String> tags;
    private boolean tagsPresent;

    public FilmmakerProfilePatchRequest() {
    }

    public String name() {
        return name;
    }

    public boolean hasName() {
        return namePresent;
    }

    @JsonSetter(value = "name", nulls = Nulls.SET)
    public void setName(String name) {
        this.name = name;
        this.namePresent = true;
    }

    public String email() {
        return email;
    }

    public boolean hasEmail() {
        return emailPresent;
    }

    @JsonSetter(value = "email", nulls = Nulls.SET)
    public void setEmail(String email) {
        this.email = email;
        this.emailPresent = true;
    }

    public String bio() {
        return bio;
    }

    public boolean hasBio() {
        return bioPresent;
    }

    @JsonSetter(value = "bio", nulls = Nulls.SET)
    public void setBio(String bio) {
        this.bio = bio;
        this.bioPresent = true;
    }

    public List<String> tags() {
        return tags;
    }

    public boolean hasTags() {
        return tagsPresent;
    }

    @JsonSetter(value = "tags", nulls = Nulls.SET)
    public void setTags(List<String> tags) {
        this.tags = tags;
        this.tagsPresent = true;
    }

    @Override
    public Map<String, String> explicitNullErrors() {
        Map<String, String> errors = new LinkedHashMap<>();
        if (namePresent && name == null) {
            errors.put("name", "Name must not be null");
        }
        if (emailPresent && email == null) {
            errors.put("email", "Email must not be null");
        }
        if (bioPresent && bio == null) {
            errors.put("bio", "Bio must not be null");
        }
        if (tagsPresent && tags == null) {
            errors.put("tags", "Tags must not be null");
        }
        return errors;
    }
}
