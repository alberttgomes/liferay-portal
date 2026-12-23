/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.reference;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Albert Gomes Cabral
 */
public class SearchResultsTemplateScriptRewriterTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		_searchResultsTemplateScriptRewriter =
			new SearchResultsTemplateScriptRewriter();
	}

	@Test
	public void testRewrite() {
		String script = StringBundler.concat(
			"<#list searchResultsPortletDisplayContext.getDocuments() as ",
			"document><#assign email = (document.getField(\"agency.email\").",
			"getValue())!\"\" title = (document.getField(",
			"\"objectEntryTitle\").getValue())!\"\" />",
			"${document.get(\"objectEntryTitle\")}",
			"${document.get(locale, 'objectEntryTitle')}",
			"${entry.document.getField(\"objectEntryTitle\").value}",
			"${document.get(\"objectEntryContent\")}</#list>");

		SearchResultsTemplateScriptRewriter.Result result =
			_searchResultsTemplateScriptRewriter.rewrite(script);

		Assert.assertEquals(
			Collections.emptySet(), result.getUnsupportedFieldNames());

		String newScript = result.getScript();

		Assert.assertTrue(
			newScript,
			newScript.startsWith(
				"<#function getSearchDocumentLocalizedValue document " +
					"fieldName>"));
		Assert.assertTrue(
			newScript,
			newScript.endsWith(
				StringBundler.concat(
					"<#list searchResultsPortletDisplayContext.getDocuments() ",
					"as document><#assign email = (document.getField(",
					"\"agency.email\").getValue())!\"\" title = (",
					"getSearchDocumentLocalizedValue(document, ",
					"\"objectEntryTitle\"))!\"\" />",
					"${getSearchDocumentLocalizedValue(document, ",
					"\"objectEntryTitle\")}${getSearchDocumentLocalizedValue(",
					"document, \"objectEntryTitle\")}",
					"${getSearchDocumentLocalizedValue(entry.document, ",
					"\"objectEntryTitle\")}${getSearchDocumentLocalizedValue(",
					"document, \"objectEntryContent\")}</#list>")));

		// The rewritten script is not rewritten again

		result = _searchResultsTemplateScriptRewriter.rewrite(newScript);

		Assert.assertEquals(
			Collections.emptySet(), result.getUnsupportedFieldNames());
		Assert.assertEquals(newScript, result.getScript());

		Assert.assertEquals(
			1,
			StringUtil.count(
				newScript, "<#function getSearchDocumentLocalizedValue"));
	}

	@Test
	public void testRewriteWhenFieldIsNotReferenced() {
		String script =
			"<#list entries as entry>${entry.getHighlightedTitle()}</#list>";

		SearchResultsTemplateScriptRewriter.Result result =
			_searchResultsTemplateScriptRewriter.rewrite(script);

		Assert.assertEquals(
			Collections.emptySet(), result.getUnsupportedFieldNames());
		Assert.assertEquals(script, result.getScript());
	}

	@Test
	public void testRewriteWhenFtlDirectiveIsUsed() {
		String ftlDirective =
			"<#-- Search results -->\n<#ftl strip_whitespace=true>";

		SearchResultsTemplateScriptRewriter.Result result =
			_searchResultsTemplateScriptRewriter.rewrite(
				ftlDirective + "\n${document.get(\"objectEntryTitle\")}");

		Assert.assertEquals(
			Collections.emptySet(), result.getUnsupportedFieldNames());

		String newScript = result.getScript();

		Assert.assertTrue(
			newScript,
			newScript.startsWith(
				ftlDirective +
					"<#function getSearchDocumentLocalizedValue document " +
						"fieldName>"));
		Assert.assertTrue(
			newScript,
			newScript.endsWith(
				"\n${getSearchDocumentLocalizedValue(document, " +
					"\"objectEntryTitle\")}"));

		result = _searchResultsTemplateScriptRewriter.rewrite(newScript);

		Assert.assertEquals(newScript, result.getScript());
	}

	@Test
	public void testRewriteWhenReferenceIsUnsupported() {

		// A reference that cannot be rewritten is reported and left as is

		String script = StringBundler.concat(
			"<#assign fieldName = \"objectEntryTitle\" />",
			"${document.get(fieldName)}",
			"${document.get(\"objectEntryTitle\")}");

		SearchResultsTemplateScriptRewriter.Result result =
			_searchResultsTemplateScriptRewriter.rewrite(script);

		Assert.assertEquals(
			Collections.singleton("objectEntryTitle"),
			result.getUnsupportedFieldNames());

		String newScript = result.getScript();

		Assert.assertTrue(
			newScript,
			newScript.endsWith(
				StringBundler.concat(
					"<#assign fieldName = \"objectEntryTitle\" />",
					"${document.get(fieldName)}",
					"${getSearchDocumentLocalizedValue(document, ",
					"\"objectEntryTitle\")}")));

		// A receiver that is not a plain variable is not rewritten

		script = "${entry.getDocument().get(\"objectEntryTitle\")}";

		result = _searchResultsTemplateScriptRewriter.rewrite(script);

		Assert.assertEquals(
			Collections.singleton("objectEntryTitle"),
			result.getUnsupportedFieldNames());
		Assert.assertEquals(script, result.getScript());
	}

	@Test
	public void testRewriteWhenSquareBracketSyntaxIsUsed() {
		String script =
			"[#list documents as document]" +
				"${document.get(\"objectEntryTitle\")}[/#list]";

		SearchResultsTemplateScriptRewriter.Result result =
			_searchResultsTemplateScriptRewriter.rewrite(script);

		Assert.assertEquals(
			Collections.singleton("objectEntryTitle"),
			result.getUnsupportedFieldNames());
		Assert.assertEquals(script, result.getScript());
	}

	private SearchResultsTemplateScriptRewriter
		_searchResultsTemplateScriptRewriter;

}