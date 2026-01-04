package domainapp.modules.petowner.dom.petowner;

import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;

import org.apache.causeway.applib.annotation.PromptStyle;
import org.apache.causeway.applib.annotation.PropertyLayout;

import org.apache.causeway.applib.annotation.Where;

import org.springframework.lang.Nullable;

import org.apache.causeway.applib.annotation.Action;
import org.apache.causeway.applib.annotation.ActionLayout;
import org.apache.causeway.applib.annotation.BookmarkPolicy;
import org.apache.causeway.applib.annotation.Collection;
import org.apache.causeway.applib.annotation.DomainObject;
import org.apache.causeway.applib.annotation.DomainObjectLayout;
import org.apache.causeway.applib.annotation.Editing;
import org.apache.causeway.applib.annotation.MemberSupport;
import org.apache.causeway.applib.annotation.ObjectSupport;
import org.apache.causeway.applib.annotation.Optionality;
import org.apache.causeway.applib.annotation.Property;
import org.apache.causeway.applib.annotation.Publishing;
import org.apache.causeway.applib.annotation.TableDecorator;
import org.apache.causeway.applib.jaxb.PersistentEntityAdapter;
import org.apache.causeway.applib.services.clock.ClockService;
import org.apache.causeway.applib.services.message.MessageService;
import org.apache.causeway.applib.services.repository.RepositoryService;
import org.apache.causeway.applib.services.title.TitleService;
import org.apache.causeway.applib.value.Blob;
import org.apache.causeway.extensions.fullcalendar.applib.CalendarEventable;
import org.apache.causeway.extensions.fullcalendar.applib.value.CalendarEvent;
import org.apache.causeway.extensions.pdfjs.applib.annotations.PdfJsViewer;
import org.apache.causeway.persistence.jpa.applib.integration.CausewayEntityListener;
import org.apache.causeway.persistence.jpa.applib.types.BlobJpaEmbeddable;

import static org.apache.causeway.applib.annotation.SemanticsOf.IDEMPOTENT;
import static org.apache.causeway.applib.annotation.SemanticsOf.NON_IDEMPOTENT_ARE_YOU_SURE;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.val;

import domainapp.modules.petowner.PetOwnerModule;
import domainapp.modules.petowner.dom.pet.Pet;
import domainapp.modules.petowner.dom.pet.PetSpecies;
import domainapp.modules.petowner.types.Name;
import domainapp.modules.petowner.types.Notes;
import domainapp.modules.petowner.types.PetName;
import domainapp.modules.petowner.types.PhoneNumber;
import domainapp.modules.petowner.value.EmailAddress;


@Entity
@Table(schema= PetOwnerModule.SCHEMA,
    uniqueConstraints = {@UniqueConstraint(name = "PetOwner__name__UNQ", columnNames = {"name"})})
@EntityListeners(CausewayEntityListener.class)
@Named(PetOwnerModule.NAMESPACE + ".PetOwner")
@DomainObject
@NoArgsConstructor(access = AccessLevel.PUBLIC)
@XmlJavaTypeAdapter(PersistentEntityAdapter.class)
@ToString(onlyExplicitlyIncluded = true)
public class PetOwner implements Comparable<PetOwner> {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "id", nullable = false)
    private Long id;

    @Version
    @Column(name = "version", nullable = false)
    @Property
    @Getter @Setter
    private long version;

    public static PetOwner withName(final String name) {
        val PetOwner = new PetOwner();
        PetOwner.setName(name);
        return PetOwner;
    }

    @Inject @Transient RepositoryService repositoryService;
    @Inject @Transient TitleService titleService;
    @Inject @Transient MessageService messageService;

    @Inject @Transient ClockService clockService;

    @ObjectSupport
    public String title() {
        return getName() + (getKnownAs() != null ? " (" + getKnownAs() + ")" : "");
    }

    @Name
    @PropertyLayout
    @Column(length = Name.MAX_LEN, nullable = false, name = "name")
    @Getter @Setter @ToString.Include
    private String name;

    @Column(length = 40, nullable = true, name = "knownAs")
    @Getter @Setter
    @Property(editing = Editing.ENABLED)
    private String knownAs;

    @PhoneNumber
    @Column(length = PhoneNumber.MAX_LEN, nullable = true, name = "telephoneNumber")
    @Getter @Setter
    private String telephoneNumber;

    @jakarta.persistence.Embedded
    @Getter @Setter
    @Property(editing = Editing.ENABLED, optionality = Optionality.OPTIONAL)
    private EmailAddress emailAddress;

    @Property(editing = Editing.ENABLED)
    @PropertyLayout(named = "what3words",
            describedAs = "A 3-word address, e.g. '///apple.banana.orange'")
    @Column(length = 64, nullable = true, name = "what3words")
    @Getter @Setter
    private String what3words;

    @MemberSupport public String validateWhat3words(String proposed) {
        return proposed == null || proposed.startsWith("///")
                ? null
                : "Must start with '///' (e.g. '///apple.banana.orange')";
    }

    @Notes
    @Column(length = Notes.MAX_LEN, nullable = true)
    @Getter @Setter
    @Property(commandPublishing = Publishing.ENABLED, executionPublishing = Publishing.ENABLED)
    private String notes;

    @Collection
    @Getter
    @OneToMany(mappedBy = "petOwner", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<Pet> pets = new TreeSet<>();

    @Action
    @ActionLayout(associateWith = "pets", sequence = "1")
    public PetOwner addPet(@PetName final String name, final PetSpecies species) {
        pets.add(new Pet(this, name, species));
        return this;
    }
    @MemberSupport
    public boolean hideAddPet() {
        final int maxPets = 3;
        return getPets().size() >= maxPets;
    }
    @MemberSupport
    public String disableAddPet() {
        final int maxPets = 3;
        return getPets().size() >= maxPets
                ? "This owner already has the maximum number of pets (" + maxPets + ")"
                : null;
    }
    @MemberSupport
    public String validate0AddPet(final String name) {
        if (getPets().stream().anyMatch(x -> Objects.equals(x.getName(), name))) {
            return "This owner already has a pet called '" + name + "'";
        }
        return null;
    }

    @Action(choicesFrom = "pets")
    @ActionLayout(associateWith = "pets", sequence = "2")
    public PetOwner removePet(@PetName final Pet pet) {
        pets.remove(pet);
        return this;
    }


    @AttributeOverrides({
            @AttributeOverride(name="name",    column=@Column(name="attachment_name")),
            @AttributeOverride(name="mimeType",column=@Column(name="attachment_mimeType")),
            @AttributeOverride(name="bytes",   column=@Column(name="attachment_bytes"))
    })
    @Embedded
    private BlobJpaEmbeddable attachment;

    @PdfJsViewer
    @Property(optionality = Optionality.OPTIONAL)
    public Blob getAttachment() {
        return BlobJpaEmbeddable.toBlob(attachment);
    }
    public void setAttachment(final Blob attachment) {
        this.attachment = BlobJpaEmbeddable.fromBlob(attachment);
    }



    @Property(optionality = Optionality.OPTIONAL, editing = Editing.ENABLED)
    @Column(nullable = true)
    @Getter @Setter
    private java.time.LocalDate lastVisit;


    @Property
    public Long getDaysSinceLastVisit() {
        return getLastVisit() != null
                ? ChronoUnit.DAYS.between(getLastVisit(), clockService.getClock().nowAsLocalDate())
                : null;
    }


    @Action(semantics = IDEMPOTENT)
    @ActionLayout(
            describedAs = "Updates the name of this object, certain characters (" + Name.PROHIBITED_CHARACTERS + ") are not allowed.")
    public PetOwner updateName(
            @Name final String name) {
        setName(name);
        return this;
    }
    @MemberSupport public String default0UpdateName() {
        return getName();
    }



    @Action(semantics = IDEMPOTENT, commandPublishing = Publishing.ENABLED, executionPublishing = Publishing.ENABLED)
    public PetOwner updateAttachment(
            @Nullable final Blob attachment) {
        setAttachment(attachment);
        return this;
    }
    @MemberSupport public Blob default0UpdateAttachment() {
        return getAttachment();
    }



    public static class DeleteActionDomainEvent
            extends org.apache.causeway.applib.events.domain.ActionDomainEvent<PetOwner> {}

    @Action(
            semantics = NON_IDEMPOTENT_ARE_YOU_SURE,
            domainEvent = DeleteActionDomainEvent.class
    )
    @ActionLayout(
            describedAs = "Deletes this object from the persistent datastore")
    public void delete() {
        final String title = titleService.titleOf(this);
        messageService.informUser(String.format("'%s' deleted", title));
        repositoryService.removeAndFlush(this);
    }



    private final static Comparator<PetOwner> comparator =
            Comparator.comparing(PetOwner::getName);

    @Override
    public int compareTo(final PetOwner other) {
        return comparator.compare(this, other);
    }

}
