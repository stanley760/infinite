package io.adana.infinite.framework.common.utils;

import static org.assertj.core.api.Assertions.assertThat;

import com.google.common.collect.Lists;
import io.adana.infinite.framework.common.utils.collection.DoubleListToListUtil;
import java.util.Collections;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.junit.jupiter.api.Test;

class DoubleListToListUtilTest {

    @Test
    void testGetAllLists() {
        // Setup
        Node node = new Node();
        node.setId(1L);
        node.setName("first");
        Node childNode = new Node();
        childNode.setId(11L);
        childNode.setName("1-1node");

        Node node1 = new Node();
        node1.setId(111L);
        node1.setName("1-1-1Node");

        Node node11 = new Node();
        node11.setId(1111L);
        node11.setName("1-1-1-1Node");
        node1.setChildNode(Lists.newArrayList(node11));
        childNode.setChildNode(Lists.newArrayList(node1));
        Node nnode = new Node();
        nnode.setId(9L);
        nnode.setName("x");
        childNode.setNextNode(Lists.newArrayList(nnode));
        Node childNode2 = new Node();
        childNode2.setId(12L);
        childNode2.setName("1-2node");

        Node childNode22 = new Node();
        childNode22.setId(122L);
        childNode22.setName("1-2-2node");
        childNode2.setChildNode(Lists.newArrayList(childNode22));
        node.setChildNode(Lists.newArrayList(childNode, childNode2));

        // Run the test
        List<Node> allLists =
                DoubleListToListUtil.getAllLists(
                        Collections.singletonList(node), Node::getChildNode);

        // Verify the results
        assertThat(allLists).isNotNull();
    }
}

@Getter
@Setter
class Node {

    private Long id;

    private String name;

    private List<Node> childNode;

    private List<Node> nextNode;
}
