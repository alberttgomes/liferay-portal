/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.reference;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Set;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Albert Gomes Cabral
 */
public class ModelCallRewriterTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testRewrite() throws Exception {
		ModelCallRewriter modelCallRewriter = new ModelCallRewriter(
			new JSONFactoryImpl());

		String className = "com.liferay.journal.model.JournalArticle";
		Set<String> expressions = SetUtil.fromArray("item");

		String script = modelCallRewriter.rewrite(
			className, expressions,
			StringBundler.concat(
				"[#list collectionObjectList as item]${item.getTitle(locale)}",
				"${item.urlTitle}${item.getGroupId()}${item.getArticleId()}",
				"${other.getTitle()}[/#list]"));

		Assert.assertEquals(
			StringBundler.concat(
				"[#list collectionObjectList as item]",
				"${item.getTitleValue(locale.toString())}",
				"${(item.getURLTitle(locale)!\"\")}${item.getGroupId()}",
				"${item.getArticleId()}${other.getTitle()}[/#list]"),
			script);
		Assert.assertEquals(
			SetUtil.fromArray("getGroupId"),
			modelCallRewriter.getChangedMethodNames(
				className, expressions, script));
		Assert.assertEquals(
			SetUtil.fromArray("getArticleId"),
			modelCallRewriter.getUnsupportedMethodNames(
				className, expressions, script));
	}

}