package org.javers.core.metamodel.scanner

import spock.lang.Specification
import spock.lang.Unroll

import static org.javers.core.metamodel.scanner.DisplayFieldGuesser.guessDisplayFields

class DisplayFieldGuesserTest extends Specification {

    @Unroll
    def "should guess #expected when fields contain name pair #fieldsList"() {
        given:
        def fields = fieldsList

        when:
        def result = guessDisplayFields(fields)

        then:
        result == expected

        where:
        fieldsList                                        | expected
        ["age", "firstName", "sex", "lastName"]           | ["firstName", "lastName"]
        ["givenName", "familyName"]                       | ["givenName", "familyName"]
        ["givenName", "surname"]                          | ["givenName", "surname"]
        ["forename", "surname"]                           | ["forename", "surname"]
    }

    def "should preserve original field casing when matching name pair"() {
        given:
        def fields = ["name", "Surname", "FirstName"]

        expect:
        guessDisplayFields(fields) == ["FirstName", "Surname"]
    }

    def "should prefer higher priority name pair over lower priority name pair"() {
        given:
        def fields = ["firstName", "surname", "givenName", "familyName"]

        expect:
        guessDisplayFields(fields) == ["firstName", "surname"]
    }

    def "should prefer name pair over exact match fields"() {
        given:
        def fields = ["title", "firstName", "lastName"]

        expect:
        guessDisplayFields(fields) == ["firstName", "lastName"]
    }

    @Unroll
    def "should match exact field #expected for #fieldsList"() {
        given:
        def fields = fieldsList

        when:
        def result = guessDisplayFields(fields)

        then:
        result == expected

        where:
        fieldsList                                        | expected
        ["other","displayName"]                           | ["displayName"]
        ["other","name"]                                  | ["name"]
        ["other","title"]                                 | ["title"]
        ["other","label"]                                 | ["label"]
        ["other","code"]                                  | ["code"]
        ["other","caption"]                               | ["caption"]
    }

    def "should match exact field case-insensitively while preserving original name"() {
        expect:
        guessDisplayFields(["DISPLAYNAME", "age"]) == ["DISPLAYNAME"]
    }

    def "should match exact fields in priority order"() {
        given:
        def fields = ["caption", "code", "label", "title", "name", "displayName"]

        expect:
        guessDisplayFields(fields) == ["displayName"]
    }

    def "should match first field ending with name when no exact field matches"() {
        expect:
        guessDisplayFields(["age", "companyName", "departmentName"]) == ["companyName"]
    }

    def "should not match field that contains name as prefix"() {
        expect:
        guessDisplayFields(["nameCompany", "age"]) == []
    }

    def "should return empty list when no display field matches"() {
        given:
        def fields = ["age", "sex", "active"]

        when:
        def result = guessDisplayFields(fields)

        then:
        result == []
    }

    def "should return empty list when field list is empty"() {
        expect:
        guessDisplayFields([]) == []
        guessDisplayFields(null) == []
    }

    @Unroll
    def "should guess display fields for HATEOAS #entityName domain model"() {
        given:
        def fields = candidateFields

        when:
        def result = guessDisplayFields(fields)

        then:
        result == expected

        where:
        entityName          | candidateFields                    | expected
        "Employee (basics)" | ["firstName", "lastName", "role"]  | ["firstName", "lastName"]
        "Book"              | ["title", "author", "isbn"]        | ["title"]
        "User"              | ["name", "email"]                  | ["name"]
    }
}