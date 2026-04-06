package jdbc;

/**
 * Spring Boot 3 兼容垫片：
 *
 * <p>当前工程使用的 Spring Boot 版本中，DataSourceAutoConfiguration 的包名已发生变更。
 * 但部分第三方库（例如 MyBatis-Plus 旧版自动配置）在注解属性里仍引用旧包名，
 * 会在解析注解时触发 ClassNotFoundException 并导致应用启动失败。</p>
 *
 * <p>该类仅用于让注解解析阶段能够成功完成，不提供任何实际自动配置能力。</p>
 */
public final class DataSourceAutoConfiguration {
    private DataSourceAutoConfiguration() {
    }
}
