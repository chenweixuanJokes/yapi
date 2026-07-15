package dev.yapi.application.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.naming.Context;
import javax.naming.NamingEnumeration;
import javax.naming.NamingException;
import javax.naming.directory.Attributes;
import javax.naming.directory.InitialDirContext;
import javax.naming.directory.SearchControls;
import javax.naming.directory.SearchResult;
import java.util.Hashtable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * LDAP 服务。对应原 {@code server/utils/ldap.js}。
 *
 * <p>{@code yapi.ldap.enabled=false} 时所有方法返回 null / 抛 {@link IllegalStateException}。
 */
@Service
public class LdapService {

    private static final Logger LOG = LoggerFactory.getLogger(LdapService.class);

    private final boolean enabled;
    private final String server;
    private final String baseDn;
    private final String bindPassword;
    private final String searchDn;
    private final String searchStandard;

    public LdapService(
        @Value("${yapi.ldap.enabled:false}") boolean enabled,
        @Value("${yapi.ldap.server:}") String server,
        @Value("${yapi.ldap.base-dn:}") String baseDn,
        @Value("${yapi.ldap.bind-password:}") String bindPassword,
        @Value("${yapi.ldap.search-dn:}") String searchDn,
        @Value("${yapi.ldap.search-standard:uid}") String searchStandard
    ) {
        this.enabled = enabled;
        this.server = server;
        this.baseDn = baseDn;
        this.bindPassword = bindPassword;
        this.searchDn = searchDn;
        this.searchStandard = searchStandard;
    }

    public boolean isEnabled() { return enabled; }

    /**
     * 用 email/password 绑定 LDAP 查询用户属性。
     *
     * @return LDAP 返回的属性 Map；未启用时抛 IllegalStateException
     */
    public Map<String, String> authenticate(String email, String password) {
        if (!enabled) {
            throw new IllegalStateException("LDAP 未启用");
        }
        Hashtable<String, String> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.ldap.LdapCtxFactory");
        env.put(Context.PROVIDER_URL, server);
        env.put(Context.SECURITY_AUTHENTICATION, "simple");
        // 用 admin bind + search 模式：先用 searchDn + bindPassword 查用户，再用结果 DN + 用户密码二次绑定
        String userDn = searchUserDn(email);
        if (userDn == null) {
            throw new IllegalStateException("LDAP 找不到用户: " + email);
        }
        env.put(Context.SECURITY_PRINCIPAL, userDn);
        env.put(Context.SECURITY_CREDENTIALS, password);
        InitialDirContext ctx = null;
        try {
            ctx = new InitialDirContext(env);
            return fetchAttributes(ctx, userDn);
        } catch (NamingException e) {
            LOG.warn("LDAP auth failed: {}", e.getMessage());
            throw new IllegalStateException("LDAP 认证失败: " + e.getMessage());
        } finally {
            if (ctx != null) try { ctx.close(); } catch (NamingException ignored) {}
        }
    }

    private String searchUserDn(String email) {
        Hashtable<String, String> env = new Hashtable<>();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.ldap.LdapCtxFactory");
        env.put(Context.PROVIDER_URL, server);
        env.put(Context.SECURITY_AUTHENTICATION, "simple");
        env.put(Context.SECURITY_PRINCIPAL, searchDn);
        env.put(Context.SECURITY_CREDENTIALS, bindPassword);
        InitialDirContext ctx = null;
        try {
            ctx = new InitialDirContext(env);
            SearchControls sc = new SearchControls();
            sc.setSearchScope(SearchControls.SUBTREE_SCOPE);
            String filter = String.format("(%s=%s)", searchStandard, email);
            NamingEnumeration<SearchResult> results = ctx.search(baseDn, filter, sc);
            if (results.hasMore()) {
                return results.next().getNameInNamespace();
            }
            return null;
        } catch (NamingException e) {
            LOG.warn("LDAP search failed: {}", e.getMessage());
            return null;
        } finally {
            if (ctx != null) try { ctx.close(); } catch (NamingException ignored) {}
        }
    }

    private Map<String, String> fetchAttributes(InitialDirContext ctx, String userDn) throws NamingException {
        Attributes attrs = ctx.getAttributes(userDn);
        Map<String, String> result = new LinkedHashMap<>();
        NamingEnumeration<String> ids = attrs.getIDs();
        while (ids.hasMore()) {
            String id = ids.next();
            result.put(id, attrs.get(id).get().toString());
        }
        return result;
    }
}
