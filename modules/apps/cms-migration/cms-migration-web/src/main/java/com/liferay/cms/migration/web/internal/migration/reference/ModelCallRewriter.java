/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.reference;

import com.liferay.object.model.ObjectEntry;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.util.StringUtil;

import java.lang.reflect.Method;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Albert Gomes Cabral
 */
public class ModelCallRewriter {

	public ModelCallRewriter(JSONFactory jsonFactory) throws Exception {
		JSONObject jsonObject = jsonFactory.createJSONObject(
			StringUtil.read(
				ModelCallRewriter.class,
				"dependencies/template_script_rewriter.json"));

		_modelsJSONObject = jsonObject.getJSONObject("models");

		for (Method method : ObjectEntry.class.getMethods()) {
			_objectEntryMethodNames.add(method.getName());
		}
	}

	public Set<String> getChangedMethodNames(
		String className, Set<String> expressions, String script) {

		Set<String> methodNames = _getMethodNames(expressions, script);

		methodNames.retainAll(_getChangedMethodNames(className));

		return methodNames;
	}

	public Set<String> getUnsupportedMethodNames(
		String className, Set<String> expressions, String script) {

		Set<String> methodNames = _getMethodNames(expressions, script);

		methodNames.removeAll(_getChangedMethodNames(className));
		methodNames.removeAll(_objectEntryMethodNames);

		return methodNames;
	}

	public String rewrite(
		String className, Set<String> expressions, String script) {

		JSONObject jsonObject = _modelsJSONObject.getJSONObject(className);

		JSONArray replacementsJSONArray = jsonObject.getJSONArray(
			"replacements");

		for (String expression : expressions) {
			for (int i = 0; i < replacementsJSONArray.length(); i++) {
				JSONObject replacementJSONObject =
					replacementsJSONArray.getJSONObject(i);

				String from = replacementJSONObject.getString("from");

				if (!from.contains(_PLACEHOLDER_ENTRY)) {
					continue;
				}

				from = StringUtil.replace(from, _PLACEHOLDER_ENTRY, expression);

				String to = Matcher.quoteReplacement(
					StringUtil.replace(
						replacementJSONObject.getString("to"),
						_PLACEHOLDER_ENTRY, expression));

				script = script.replaceAll(
					_REGEX_BOUNDARY + Pattern.quote(from), to);

				String propertyName = _getPropertyName(expression, from);

				if (propertyName != null) {
					script = script.replaceAll(
						_REGEX_BOUNDARY + Pattern.quote(propertyName) +
							"(?![\\w(])",
						to);
				}
			}
		}

		return script;
	}

	private Set<String> _getChangedMethodNames(String className) {
		JSONObject jsonObject = _modelsJSONObject.getJSONObject(className);

		return JSONUtil.toStringSet(
			jsonObject.getJSONArray("changedMethodNames"));
	}

	private Set<String> _getMethodNames(
		Set<String> expressions, String script) {

		Set<String> methodNames = new LinkedHashSet<>();

		for (String expression : expressions) {
			Pattern pattern = Pattern.compile(
				_REGEX_BOUNDARY + Pattern.quote(expression) + "\\.(\\w+)\\(");

			Matcher matcher = pattern.matcher(script);

			while (matcher.find()) {
				methodNames.add(matcher.group(1));
			}
		}

		return methodNames;
	}

	private String _getPropertyName(String expression, String from) {
		String prefix = expression + ".get";

		if (!from.startsWith(prefix) ||
			!from.endsWith(
				StringPool.OPEN_PARENTHESIS + StringPool.CLOSE_PARENTHESIS)) {

			return null;
		}

		String name = from.substring(prefix.length(), from.length() - 2);

		return StringBundler.concat(
			expression, StringPool.PERIOD,
			StringUtil.toLowerCase(name.substring(0, 1)), name.substring(1));
	}

	private static final String _PLACEHOLDER_ENTRY = "[$ENTRY$]";

	private static final String _REGEX_BOUNDARY = "(?<![\\w.])";

	private final JSONObject _modelsJSONObject;
	private final Set<String> _objectEntryMethodNames = new LinkedHashSet<>();

}