package io.adana.infinite.system.api.fileinfo;

/**
 * 文件信息 RPC 服务接口
 *
 * <p>基于 infinite-spring-boot-starter-rpc 实现，使用 Dubbo + Feign 混合调用方式
 *
 * <p>RPC 接口仅暴露查询操作，符合跨服务调用不应触发命令的设计原则。
 *
 * @author stanley
 */
public interface FileInfoRpcApi {

    /**
     * 根据文件ID查询文件路径
     *
     * @param fileInfoId 文件信息ID
     * @return 文件存储路径
     */
    String getFilePathById(Long fileInfoId);

    /**
     * 根据文件MD5查询文件ID
     *
     * @param md5 文件MD5
     * @return 文件信息ID，不存在则返回 null
     */
    Long getIdByMd5(String md5);
}
