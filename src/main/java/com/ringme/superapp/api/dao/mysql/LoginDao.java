package com.ringme.superapp.api.dao.mysql;

import com.google.gson.Gson;
import com.ringme.superapp.api.dao.mysql.entity.Users_Login;
import com.ringme.superapp.api.utils.ReengUtils;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

@Repository
@Log4j2
public class LoginDao {
    @Autowired
    @Qualifier("superappNamedJdbcTemplate")
    private NamedParameterJdbcTemplate superappJdbcTemplate;

    public void savePassword(String username, String password) {
        String SQL = "INSERT INTO users_login(username,password) VALUES(:username,:password);";
        try {
            superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("username", username)
                    .addValue("password", password));
        } catch (Exception e) {
            log.error("savePassword|Username|" + username + "|Password|" + password + "|Exception|" + e.getMessage(), e);
        }
    }

    public boolean isPhoneNumberExist(String username) {
        String SQL = "SELECT * FROM users_login WHERE username = :username AND password is not null";
        try {
            List<Users_Login> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("username", username), new RowMapper<Users_Login>() {
                @Override
                public Users_Login mapRow(ResultSet resultSet, int i) throws SQLException {
                    Users_Login usersLogin = new Users_Login();
                    usersLogin.setUsername(resultSet.getString("username"));
                    usersLogin.setPassword(resultSet.getString("password"));
                    return usersLogin;
                }
            });
            if (list.size() > 0) {
                return true;
            }
        } catch (Exception e) {
            log.error("isPhoneNumberExist|Username|" + username + "|Exception|" + e.getMessage(), e);
        }
        return false;
    }

    public Users_Login getUser(String username) {
        String SQL = "SELECT * FROM users_login WHERE username = :username AND password is not null";
        try {
            List<Users_Login> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("username", username), new RowMapper<Users_Login>() {
                @Override
                public Users_Login mapRow(ResultSet resultSet, int i) throws SQLException {
                    Users_Login usersLogin = new Users_Login();
                    usersLogin.setId(resultSet.getString("id"));
                    usersLogin.setUsername(resultSet.getString("username"));
                    usersLogin.setPassword(resultSet.getString("password"));
                    return usersLogin;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }

        } catch (Exception e) {
            log.error("getUser|Username|" + username + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public int is_Sigin(Users_Login usersLogin, String token, long date) {
        String SQL = "UPDATE users SET token = :token, token_expired = :token_expired WHERE username = :username";
        try {
            return superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("token", token)
                    .addValue("token_expired", date)
                    .addValue("username", usersLogin.getUsername()));
        } catch (Exception e) {
            log.error("is_Sigin|Username|" + usersLogin.getUsername() + "|Token|" + token + "|Token Expire|" + date + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public int updatePassword(Users_Login usersLogin, String newPassword) {
        String SQL = "UPDATE users_login SET password=:password WHERE id = :id";
        try {
            return superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("id", usersLogin.getId())
                    .addValue("password", newPassword));
        } catch (Exception e) {
            log.error("updatePassword|Username|" + usersLogin.getUsername() + "|Password|" + newPassword + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public int is_Sigin(Users_Login usersLogin, String code) {
        String SQL = "UPDATE users SET password = :code WHERE username = :username";
        try {
            return superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("code", code)
                    .addValue("username", usersLogin.getUsername()));
        } catch (Exception e) {
            log.error("is_Sigin|Username|" + usersLogin.getUsername() + "|Code|" + code + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }

    public Users_Login getUserOTP(String username) {
        String SQL = "SELECT * FROM users WHERE username =:username";
        try {
            List<Users_Login> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("username", username), new RowMapper<Users_Login>() {
                @Override
                public Users_Login mapRow(ResultSet resultSet, int i) throws SQLException {
                    Users_Login usersLogin = new Users_Login();
                    usersLogin.setUsername(resultSet.getString("username"));
                    usersLogin.setPassword(resultSet.getString("password"));
                    return usersLogin;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }
        } catch (Exception e) {
            log.error("getUserOTP|Username|" + username + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public Users_Login getBiometryUser(String username, String deviceId) {
            String SQL = "SELECT * FROM users_login WHERE username = :username AND device_id = :device_id";
        try {
            List<Users_Login> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("username", username)
                    .addValue("device_id", deviceId), new RowMapper<Users_Login>() {
                @Override
                public Users_Login mapRow(ResultSet resultSet, int i) throws SQLException {
                    Users_Login usersLogin = new Users_Login();
                    usersLogin.setUsername(resultSet.getNString("username"));
                    usersLogin.setDevice_id(resultSet.getString("device_id"));
                    usersLogin.setOtp(resultSet.getString("otp"));
                    usersLogin.setIs_register(resultSet.getInt("is_register"));
                    return usersLogin;
                }
            });
            if (list.size() > 0) {
                log.info("DATA|" + new Gson().toJson(list.get(0)));
                return list.get(0);
            } else {
                String otp = ReengUtils.genCode(100000, 999999);
                String SQL_INSERT = "INSERT INTO users_login(username,device_id,otp) VALUES(:username,:device_id,:otp)";
                superappJdbcTemplate.update(SQL_INSERT, new MapSqlParameterSource()
                        .addValue("username", username)
                        .addValue("device_id", deviceId)
                        .addValue("otp", otp));
                Users_Login usersLogin = new Users_Login();
                usersLogin.setUsername(username);
                usersLogin.setDevice_id(deviceId);
                usersLogin.setOtp(otp);
                usersLogin.setIs_register(0);
                log.info("DATA|" + new Gson().toJson(usersLogin));
                return usersLogin;
            }

        } catch (Exception e) {
            log.error("getBiometryUser|Username|" + username + "|Device_id|" + deviceId + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public Users_Login getBiometryRegister(String username, String device_id) {
        String SQL = "SELECT * FROM users_login WHERE username = :username AND device_id = :device_id";
        try {
            List<Users_Login> list = superappJdbcTemplate.query(SQL, new MapSqlParameterSource()
                    .addValue("username", username)
                    .addValue("device_id", device_id), new RowMapper<Users_Login>() {
                @Override
                public Users_Login mapRow(ResultSet resultSet, int i) throws SQLException {
                    Users_Login usersLogin = new Users_Login();
                    usersLogin.setId(resultSet.getString("id"));
                    usersLogin.setUsername(resultSet.getString("username"));
                    usersLogin.setDevice_id(resultSet.getString("device_id"));
                    usersLogin.setOtp(resultSet.getString("otp"));
                    return usersLogin;
                }
            });
            if (list.size() > 0) {
                return list.get(0);
            }

        } catch (Exception e) {
            log.error("getBiometryRegister|Username|" + username + "|Device_id|" + device_id + "|Exception|" + e.getMessage(), e);
        }
        return null;
    }

    public int saveBiometryUser(Users_Login usersLogin) {
        String SQL = "UPDATE users_login SET is_register = 1 WHERE id = :id";
        try {
            return superappJdbcTemplate.update(SQL, new MapSqlParameterSource()
                    .addValue("id", usersLogin.getId()));
        } catch (Exception e) {
            log.error("saveBiometryUser|" + new Gson().toJson(usersLogin) + "|Exception|" + e.getMessage(), e);
        }
        return 0;
    }
}
