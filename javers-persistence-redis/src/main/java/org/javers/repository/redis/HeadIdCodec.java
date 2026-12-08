package org.javers.repository.redis;

import org.javers.core.commit.CommitId;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.nio.charset.StandardCharsets;

/**
 * Encodes the head CommitId as plain text, e.g. "12.00".
 * <br/>
 * Head ids written by javers-persistence-redis 7.8.0 as Java-serialized CommitId
 * are still readable, but only CommitId is allowed to be deserialized.
 */
class HeadIdCodec {
    private static final ObjectInputFilter LEGACY_HEAD_ID_FILTER = ObjectInputFilter.Config.createFilter(
            "maxdepth=1;maxrefs=1;maxbytes=512;" + CommitId.class.getName() + ";!*");

    static byte[] encode(CommitId commitId) {
        return commitId.value().getBytes(StandardCharsets.UTF_8);
    }

    static CommitId decode(byte[] bytes) {
        if (isJavaSerialized(bytes)) {
            return decodeLegacy(bytes);
        }
        return CommitId.valueOf(new String(bytes, StandardCharsets.UTF_8));
    }

    private static boolean isJavaSerialized(byte[] bytes) {
        return bytes.length >= 2 && bytes[0] == (byte) 0xAC && bytes[1] == (byte) 0xED;
    }

    private static CommitId decodeLegacy(byte[] bytes) {
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
            in.setObjectInputFilter(LEGACY_HEAD_ID_FILTER);
            return (CommitId) in.readObject();
        } catch (IOException | ClassNotFoundException e) {
            throw new IllegalStateException("can't read head id from Redis", e);
        }
    }
}
