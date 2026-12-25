package org.javers.core.metamodel.type

import org.javers.common.exception.JaversException
import org.javers.common.exception.JaversExceptionCode
import org.javers.core.JaversBuilder
import org.javers.core.MappingStyle
import org.javers.core.metamodel.annotation.DiffIgnore
import org.javers.core.metamodel.annotation.DisplayName
import org.javers.core.metamodel.annotation.Id
import org.javers.core.metamodel.annotation.Value
import org.javers.core.metamodel.clazz.EntityDefinition
import spock.lang.Specification
import spock.lang.Unroll

import static org.javers.core.metamodel.clazz.EntityDefinitionBuilder.entityDefinition

class EntityTypeDisplayNameTest extends Specification {

    static class Product {
        @Id String sku
        @DisplayName String internalCode
        String description

        @Id String getSku() { sku }

        @DisplayName String getInternalCode() { internalCode }
    }

    @Unroll
    def "should use the property annotated with @DisplayName as display name in #mappingStyle mapping style"() {
        given:
        def typeFactory = TypeFactoryTest.create(mappingStyle)

        when:
        EntityType entity = typeFactory.create(new EntityDefinition(Product))

        then:
        entity.displayNameProperties*.name == ["internalCode"]

        where:
        mappingStyle << [MappingStyle.FIELD, MappingStyle.BEAN]
    }

    static class Employee {
        @Id Long id
        @DisplayName String given
        int age
        @DisplayName String family
    }

    def "should use all properties annotated with @DisplayName in declaration order"() {
        given:
        def typeFactory = TypeFactoryTest.create(MappingStyle.FIELD)

        when:
        EntityType entity = typeFactory.create(new EntityDefinition(Employee))

        then:
        entity.displayNameProperties*.name == ["given", "family"]
    }

    static class OrderedEmployee {
        @Id Long id
        @DisplayName(order = 2) String family
        int age
        @DisplayName(order = 1) String given

        @Id Long getId() { id }

        @DisplayName(order = 2) String getFamily() { family }

        @DisplayName(order = 1) String getGiven() { given }
    }

    @Unroll
    def "should order properties annotated with @DisplayName by order attribute in #mappingStyle mapping style"() {
        given:
        def typeFactory = TypeFactoryTest.create(mappingStyle)

        when:
        EntityType entity = typeFactory.create(new EntityDefinition(OrderedEmployee))

        then:
        entity.displayNameProperties*.name == ["given", "family"]

        where:
        mappingStyle << [MappingStyle.FIELD, MappingStyle.BEAN]
    }

    static class Department {
        @Id Long id
        String name
        @DisplayName String myCode
    }

    def "should prefer properties annotated with @DisplayName over guessed ones"() {
        given:
        def typeFactory = TypeFactoryTest.create(MappingStyle.FIELD)

        when:
        EntityType entity = typeFactory.create(new EntityDefinition(Department))

        then:
        entity.displayNameProperties*.name == ["myCode"]
    }

    static class Account {
        @Id @DisplayName String login
        String title
    }

    def "should allow a property to be both Id and display name"() {
        given:
        def typeFactory = TypeFactoryTest.create(MappingStyle.FIELD)

        when:
        EntityType entity = typeFactory.create(new EntityDefinition(Account))

        then:
        entity.idProperty.name == "login"
        entity.displayNameProperties*.name == ["login"]
    }

    static class Person {
        @Id Long id
        int age
        String firstName
        String lastName

        @Id Long getId() { id }
    }

    @Unroll
    def "should guess display name properties when no property is annotated with @DisplayName in #mappingStyle mapping style"() {
        given:
        def typeFactory = TypeFactoryTest.create(mappingStyle)

        when:
        EntityType entity = typeFactory.create(new EntityDefinition(Person))

        then:
        entity.displayNameProperties*.name == ["firstName", "lastName"]

        where:
        mappingStyle << [MappingStyle.FIELD, MappingStyle.BEAN]
    }

    static class Sensor {
        @Id Long id
        int reading
        boolean active
    }

    def "should have no display name properties when none is annotated and none can be guessed"() {
        given:
        def typeFactory = TypeFactoryTest.create(MappingStyle.FIELD)

        when:
        EntityType entity = typeFactory.create(new EntityDefinition(Sensor))

        then:
        entity.displayNameProperties.isEmpty()
    }

    static class FullName {
        String first
        String last
    }

    static class TeamWithEntityName {
        @Id Long id
        Person name
        String title
    }

    static class TeamWithValueObjectName {
        @Id Long id
        FullName name
        String title
    }

    static class TeamWithCollectionName {
        @Id Long id
        List<String> name
        String title
    }

    @Unroll
    def "should guess only Primitive or Value properties as display name (#entityClass.simpleName)"() {
        given:
        def typeFactory = TypeFactoryTest.create(MappingStyle.FIELD)

        when:
        EntityType entity = typeFactory.create(new EntityDefinition(entityClass))

        then:
        entity.displayNameProperties*.name == ["title"]

        where:
        entityClass << [TeamWithEntityName, TeamWithValueObjectName, TeamWithCollectionName]
    }

    enum Rank { GOLD, SILVER }

    static class TeamWithEnumName {
        @Id Long id
        Rank name
        String title
    }

    @Value
    static class Code {
        String value
    }

    static class TeamWithValueName {
        @Id Long id
        Code name
        String title
    }

    @Unroll
    def "should guess enum and @Value properties as display name (#entityClass.simpleName)"() {
        given:
        def typeFactory = TypeFactoryTest.create(MappingStyle.FIELD)

        when:
        EntityType entity = typeFactory.create(new EntityDefinition(entityClass))

        then:
        entity.displayNameProperties*.name == ["name"]

        where:
        entityClass << [TeamWithEnumName, TeamWithValueName]
    }

    static class Category {
        @Id Long id
        Category parent
        String title
    }

    def "should guess display name for a self-referencing Entity"() {
        given:
        def typeFactory = TypeFactoryTest.create(MappingStyle.FIELD)

        when:
        EntityType entity = typeFactory.create(new EntityDefinition(Category))

        then:
        entity.displayNameProperties*.name == ["title"]
    }

    static class Patient {
        @Id Long id
        @DiffIgnore String name
        String title
    }

    def "should not guess a @DiffIgnore property as display name"() {
        given:
        def typeFactory = TypeFactoryTest.create(MappingStyle.FIELD)

        when:
        EntityType entity = typeFactory.create(new EntityDefinition(Patient))

        then:
        entity.displayNameProperties*.name == ["title"]
    }

    static class HiddenProduct {
        @Id String sku
        @DisplayName @DiffIgnore String internalCode
        String label
    }

    def "should not use a @DiffIgnore property as display name even when annotated with @DisplayName"() {
        given:
        def typeFactory = TypeFactoryTest.create(MappingStyle.FIELD)

        when:
        EntityType entity = typeFactory.create(new EntityDefinition(HiddenProduct))

        then:
        entity.displayNameProperties*.name == ["label"]
    }

    static class Machine {
        private Long id
        private String serialNumber

        @Id Long getId() { id }

        @org.junit.jupiter.api.DisplayName("serial number")
        String getSerialNumber() { serialNumber }
    }

    def "should ignore non-JaVers @DisplayName annotation"() {
        given:
        def typeFactory = TypeFactoryTest.create(MappingStyle.BEAN)

        when:
        EntityType entity = typeFactory.create(new EntityDefinition(Machine))

        then:
        entity.displayNameProperties.isEmpty()
    }

    def "should prefer display name properties from EntityDefinition over @DisplayName"() {
        given:
        def typeFactory = TypeFactoryTest.create(MappingStyle.FIELD)
        def definition = entityDefinition(Employee)
                .withDisplayNamePropertyNames("family", "given")
                .build()

        when:
        EntityType entity = typeFactory.create(definition)

        then:
        entity.displayNameProperties*.name == ["family", "given"]
    }

    def "should fail when display name property from EntityDefinition doesn't exist"() {
        given:
        def typeFactory = TypeFactoryTest.create(MappingStyle.FIELD)
        def definition = entityDefinition(Product)
                .withDisplayNamePropertyNames("zonk")
                .build()

        when:
        typeFactory.create(definition)

        then:
        JaversException e = thrown()
        e.code == JaversExceptionCode.PROPERTY_NOT_FOUND
    }

    def "should have no display name properties for a ShallowReference Entity"() {
        given:
        def typeFactory = TypeFactoryTest.create(MappingStyle.FIELD)
        def definition = entityDefinition(Product)
                .withShallowReference()
                .build()

        when:
        EntityType entity = typeFactory.create(definition)

        then:
        entity instanceof ShallowReferenceType
        entity.displayNameProperties.isEmpty()
    }

    static class Book {
        @Id String isbn
        String title
        String author
    }

    static class Ebook extends Book {
        @DisplayName
        String ebookTitle
    }

    def "should recalculate displayName properties when inferring Entity for a subclass"() {
        given:
        def javers = JaversBuilder.javers().build()

        when:
        def book = javers.getTypeMapping(Book)
        def ebook = javers.getTypeMapping(Ebook) //from prototype

        then:
        book.baseJavaClass == Book
        book.displayNameProperties*.name == ["title"]

        ebook.baseJavaClass == Ebook
        ebook.displayNameProperties*.name == ["ebookTitle"]
    }

    static class Article {
        @Id Long id
        String headline
        String author
    }

    static class NewsArticle extends Article {
        String name
    }

    def "should not inherit display name properties from EntityDefinition of the parent when inferring Entity for a subclass"() {
        given:
        def javers = JaversBuilder.javers()
                .registerEntity(entityDefinition(Article)
                        .withDisplayNamePropertyNames("author", "headline")
                        .build())
                .build()

        when:
        def article = javers.getTypeMapping(Article)
        def newsArticle = javers.getTypeMapping(NewsArticle) //from prototype

        then:
        article.displayNameProperties*.name == ["author", "headline"]

        newsArticle.baseJavaClass == NewsArticle
        newsArticle.displayNameProperties*.name == ["name"]
    }

    static class OpinionArticle extends Article {
        @DisplayName String opinionTitle
    }

    def "should prefer @DisplayName of a subclass over display name properties from EntityDefinition of the parent"() {
        given:
        def javers = JaversBuilder.javers()
                .registerEntity(entityDefinition(Article)
                        .withDisplayNamePropertyNames("author", "headline")
                        .build())
                .build()

        when:
        def article = javers.getTypeMapping(Article)
        def opinionArticle = javers.getTypeMapping(OpinionArticle) //from prototype

        then:
        article.displayNameProperties*.name == ["author", "headline"]

        opinionArticle.baseJavaClass == OpinionArticle
        opinionArticle.displayNameProperties*.name == ["opinionTitle"]
    }

    def "should ignore display names of a ShallowReference Entity"() {
        when:
        def mappedType = JaversBuilder.javers().registerEntity(entityDefinition(Product)
                .withShallowReference()
                .withDisplayNamePropertyNames("code")
                .build())
                .build().getTypeMapping(Product)
        then:
        mappedType.displayNameProperties.isEmpty()
    }
}
