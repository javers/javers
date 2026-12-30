package org.javers.core.metamodel.type

import spock.lang.Specification
import spock.lang.Unroll

import static org.javers.core.metamodel.type.DisplayNamePropertyGuesser.guessDisplayNameProperties

class DisplayNamePropertyGuesserTest extends Specification {

    @Unroll
    def "should guess #expected when properties contain name pair #propertyNamesList"() {
        given:
        def propertyNames = propertyNamesList

        when:
        def result = guessDisplayNameProperties(propertyNames)

        then:
        result == expected

        where:
        propertyNamesList                                        | expected
        ["age", "firstName", "sex", "lastName"]           | ["firstName", "lastName"]
        ["givenName", "familyName"]                       | ["givenName", "familyName"]
        ["givenName", "surname"]                          | ["givenName", "surname"]
        ["forename", "surname"]                           | ["forename", "surname"]
    }

    def "should preserve original property casing when matching name pair"() {
        given:
        def propertyNames = ["name", "Surname", "FirstName"]

        expect:
        guessDisplayNameProperties(propertyNames) == ["FirstName", "Surname"]
    }

    def "should prefer higher priority name pair over lower priority name pair"() {
        given:
        def propertyNames = ["firstName", "surname", "givenName", "familyName"]

        expect:
        guessDisplayNameProperties(propertyNames) == ["firstName", "surname"]
    }

    def "should prefer name pair over exact match properties"() {
        given:
        def propertyNames = ["title", "firstName", "lastName"]

        expect:
        guessDisplayNameProperties(propertyNames) == ["firstName", "lastName"]
    }

    @Unroll
    def "should match exact property #expected for #propertyNamesList"() {
        given:
        def propertyNames = propertyNamesList

        when:
        def result = guessDisplayNameProperties(propertyNames)

        then:
        result == expected

        where:
        propertyNamesList                                        | expected
        ["other","displayName"]                           | ["displayName"]
        ["other","name"]                                  | ["name"]
        ["other","title"]                                 | ["title"]
        ["other","label"]                                 | ["label"]
        ["other","code"]                                  | ["code"]
        ["other","caption"]                               | ["caption"]
    }

    def "should match exact property case-insensitively while preserving original name"() {
        expect:
        guessDisplayNameProperties(["DISPLAYNAME", "age"]) == ["DISPLAYNAME"]
    }

    def "should match exact properties in priority order"() {
        given:
        def propertyNames = ["caption", "code", "label", "title", "name", "displayName"]

        expect:
        guessDisplayNameProperties(propertyNames) == ["displayName"]
    }

    def "should match first property ending with name when no exact property matches"() {
        expect:
        guessDisplayNameProperties(["age", "companyName", "departmentName"]) == ["companyName"]
    }

    @Unroll
    def "should match first property ending with name in alphabetical order regardless of properties order #propertyNamesList"() {
        expect:
        guessDisplayNameProperties(propertyNamesList) == ["brandName"]

        where:
        propertyNamesList << [["productName", "brandName"], ["brandName", "productName"]]
    }

    def "should not match property that contains name as prefix"() {
        expect:
        guessDisplayNameProperties(["nameCompany", "age"]) == []
    }

    def "should return empty list when no display name property matches"() {
        given:
        def propertyNames = ["age", "sex", "active"]

        when:
        def result = guessDisplayNameProperties(propertyNames)

        then:
        result == []
    }

    def "should return empty list when property list is empty"() {
        expect:
        guessDisplayNameProperties([]) == []
        guessDisplayNameProperties(null) == []
    }

    @Unroll
    def "should guess display name properties for HATEOAS #entityName domain model"() {
        given:
        def propertyNames = candidatePropertyNames

        when:
        def result = guessDisplayNameProperties(propertyNames)

        then:
        result == expected

        where:
        entityName          | candidatePropertyNames                    | expected
        "Employee (basics)" | ["firstName", "lastName", "role"]  | ["firstName", "lastName"]
        "Book"              | ["title", "author", "isbn"]        | ["title"]
        "User"              | ["name", "email"]                  | ["name"]
    }
}