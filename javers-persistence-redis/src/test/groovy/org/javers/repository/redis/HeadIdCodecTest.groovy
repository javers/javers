package org.javers.repository.redis

import org.javers.core.commit.CommitId
import spock.lang.Specification

class HeadIdCodecTest extends Specification {

    def "should encode and decode head id as plain text"() {
        given:
        def headId = new CommitId(12, 5)

        when:
        def bytes = HeadIdCodec.encode(headId)

        then:
        new String(bytes, "UTF-8") == "12.05"
        HeadIdCodec.decode(bytes) == headId
    }

    def "should decode head id stored as Java-serialized CommitId"() {
        given:
        def headId = new CommitId(7, 1)

        expect:
        HeadIdCodec.decode(javaSerialize(headId)) == headId
    }

    def "should refuse to deserialize anything other than CommitId"() {
        when:
        HeadIdCodec.decode(javaSerialize(new HashSet(["payload"])))

        then:
        def e = thrown(IllegalStateException)
        e.cause instanceof InvalidClassException
    }

    private static byte[] javaSerialize(Object o) {
        def out = new ByteArrayOutputStream()
        new ObjectOutputStream(out).withCloseable { it.writeObject(o) }
        out.toByteArray()
    }
}
